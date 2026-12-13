package javabrowser.server

import com.sun.source.tree.*
import com.sun.source.util.{JavacTask, TreePath, TreePathScanner, Trees}
import java.io.StringWriter
import java.net.URI
import java.nio.charset.StandardCharsets
import java.util.Locale
import javax.lang.model.element.{Element, ElementKind}
import javax.lang.model.`type`.{TypeKind, TypeMirror}
import javax.tools.{Diagnostic as JDiagnostic, DiagnosticCollector, JavaCompiler, JavaFileObject, SimpleJavaFileObject}
import scala.collection.mutable
import scala.jdk.CollectionConverters.*
import scala.util.Using
import scala.util.control.NonFatal

import javabrowser.shared.*

/** コードインスペクション (入力中の検査)。
  *
  *   1. javac で解析だけ行い (クラスファイルは作らない)、エラーと lint の警告を集める
  *   2. エラーがなければ、構文木を調べて初心者がつまずきやすい書き方を指摘する (kind = "inspection")
  */
final class CodeInspector(compiler: JavaCompiler, release: String):
  /** javac の lint 警告のうち、学習用に意味のあるものだけ */
  private val LintOptions = "-Xlint:all,-serial,-processing,-options,-classfile,-path"

  def inspect(code: String): CompileResult =
    val diagnostics = new DiagnosticCollector[JavaFileObject]
    val source = new SimpleJavaFileObject(URI.create("string:///Main.java"), JavaFileObject.Kind.SOURCE) {
      override def getCharContent(ignoreEncodingErrors: Boolean): CharSequence = code
    }

    Using.resource(compiler.getStandardFileManager(diagnostics, Locale.JAPAN, StandardCharsets.UTF_8)) { fm =>
      val options = List("--release", release, "-proc:none", LintOptions)
      val task    = compiler.getTask(new StringWriter, fm, diagnostics, options.asJava, null, List(source).asJava).asInstanceOf[JavacTask]
      val units   = task.parse().asScala.toList
      task.analyze()

      val compilerDiags = diagnostics.getDiagnostics.asScala.toList.flatMap { d =>
        val kind = d.getKind match
          case JDiagnostic.Kind.ERROR                                        => "error"
          case JDiagnostic.Kind.WARNING | JDiagnostic.Kind.MANDATORY_WARNING => "warning"
          case _                                                             => "note"
        Option.when(kind != "note")(
          Diagnostic(kind, d.getLineNumber, d.getColumnNumber, d.getMessage(Locale.JAPAN), d.getStartPosition, d.getEndPosition)
        )
      }
      val hasErrors = compilerDiags.exists(_.kind == "error")
      // エラーがある間は型の情報が不完全なので、独自の検査はしない
      val inspections =
        if hasErrors then Nil
        else
          try units.flatMap(u => new Inspections(Trees.instance(task), u).run())
          catch case NonFatal(_) => Nil
      CompileResult(!hasErrors, (compilerDiags ++ inspections).sortBy(d => (d.line, d.column)))
    }

/** 1 つのファイルに対する独自の検査 */
private final class Inspections(trees: Trees, unit: CompilationUnitTree):
  private val positions = trees.getSourcePositions
  private val found     = mutable.ListBuffer.empty[Diagnostic]

  def run(): List[Diagnostic] =
    Scanner.scan(unit, null)
    found.toList

  private def report(tree: Tree, message: String): Unit =
    val start = positions.getStartPosition(unit, tree)
    val end   = positions.getEndPosition(unit, tree)
    if start >= 0 then
      val lines = unit.getLineMap
      found += Diagnostic("inspection", lines.getLineNumber(start), lines.getColumnNumber(start), message, start, end.max(start))

  private def typeOf(path: TreePath, tree: Tree): Option[TypeMirror] =
    Option(trees.getTypeMirror(new TreePath(path, tree)))

  private def isString(t: Option[TypeMirror]): Boolean = t.exists(_.toString == "java.lang.String")

  private def isIntegral(t: Option[TypeMirror]): Boolean =
    t.exists(m => Set(TypeKind.INT, TypeKind.LONG, TypeKind.SHORT, TypeKind.BYTE, TypeKind.CHAR)(m.getKind))

  private def isFloating(t: Option[TypeMirror]): Boolean =
    t.exists(m => m.getKind == TypeKind.DOUBLE || m.getKind == TypeKind.FLOAT || Set("java.lang.Double", "java.lang.Float")(m.toString))

  private def isBooleanLiteral(t: Tree): Boolean = t.getKind == Tree.Kind.BOOLEAN_LITERAL

  private object Scanner extends TreePathScanner[Void, Void]:

    override def visitBinary(node: BinaryTree, p: Void): Void =
      val path = getCurrentPath
      node.getKind match
        case Tree.Kind.EQUAL_TO | Tree.Kind.NOT_EQUAL_TO =>
          if isString(typeOf(path, node.getLeftOperand)) && isString(typeOf(path, node.getRightOperand)) then
            report(node, "文字列を == / != で比べています。== は「同じオブジェクトか」を比べるので、内容を比べるには equals を使います (例: s.equals(\"abc\"))。")
          else if isBooleanLiteral(node.getLeftOperand) || isBooleanLiteral(node.getRightOperand) then
            report(node, "true / false との比較は不要です (例: if (flag == true) は if (flag)、flag == false は !flag と書けます)。")
        case Tree.Kind.DIVIDE =>
          if isIntegral(typeOf(path, node.getLeftOperand)) && isIntegral(typeOf(path, node.getRightOperand)) && assignedToFloating(path) then
            report(node, "整数同士の割り算は、小数点以下が切り捨てられてから double に代入されます。小数の結果がほしいときは (double) a / b のように片方を double にします。")
        case _ => ()
      super.visitBinary(node, p)

    /** 割り算の結果が、そのまま double / float の変数に代入されているか */
    private def assignedToFloating(path: TreePath): Boolean =
      var parent = path.getParentPath
      while parent != null && parent.getLeaf.getKind == Tree.Kind.PARENTHESIZED do parent = parent.getParentPath
      if parent == null then false
      else
        parent.getLeaf match
          case v: VariableTree   => isFloating(Option(trees.getTypeMirror(parent)))
          case a: AssignmentTree => isFloating(typeOf(parent, a.getVariable))
          case _: ReturnTree =>
            enclosingMethod(parent).exists(m => isFloating(Option(m.getReturnType).flatMap(t => typeOf(parent, t))))
          case _ => false

    private def enclosingMethod(path: TreePath): Option[MethodTree] =
      Iterator.iterate(path)(_.getParentPath).takeWhile(_ != null).map(_.getLeaf).collectFirst { case m: MethodTree => m }

    override def visitCatch(node: CatchTree, p: Void): Void =
      if node.getBlock.getStatements.isEmpty then
        report(node.getParameter, "catch ブロックが空です。例外が起きても何も表示されず、原因に気づけなくなります。少なくともメッセージを表示しましょう。")
      super.visitCatch(node, p)

    override def visitMethod(node: MethodTree, p: Void): Void =
      if node.getBody != null then checkUnusedLocals(node)
      super.visitMethod(node, p)

    /** 宣言したのに一度も使っていないローカル変数 */
    private def checkUnusedLocals(method: MethodTree): Unit =
      val declared = mutable.LinkedHashMap.empty[Element, VariableTree]
      val used     = mutable.Set.empty[Element]
      val scanner = new TreePathScanner[Void, Void] {
        override def visitVariable(v: VariableTree, p: Void): Void =
          val parentKind = getCurrentPath.getParentPath.getLeaf.getKind
          val el         = trees.getElement(getCurrentPath)
          // 引数・catch の引数・拡張 for の変数・try-with-resources は対象外
          if el != null && el.getKind == ElementKind.LOCAL_VARIABLE &&
            parentKind != Tree.Kind.ENHANCED_FOR_LOOP && parentKind != Tree.Kind.TRY && !v.getName.toString.startsWith("_")
          then declared(el) = v
          super.visitVariable(v, p)
        override def visitIdentifier(id: IdentifierTree, p: Void): Void =
          Option(trees.getElement(getCurrentPath)).foreach(used += _)
          super.visitIdentifier(id, p)
        override def visitClass(c: ClassTree, p: Void): Void =
          super.visitClass(c, p) // 匿名クラスの中での使用も数える
      }
      scanner.scan(new TreePath(getCurrentPath, method.getBody), null)
      declared.foreach { (el, v) =>
        if !used(el) then report(v, s"変数 ${v.getName} は宣言されていますが、使われていません。")
      }
