package javabrowser.server

import java.nio.charset.StandardCharsets
import java.nio.file.{Files, Path}
import scala.jdk.CollectionConverters.*
import scala.util.Using

import javabrowser.shared.*

/** 問題ディレクトリから読み込んだ 1 問 */
final case class Problem(
    id: String,
    chapter: Int,
    chapterLabel: String,
    chapterTitle: String,
    number: String,
    title: String,
    level: Int,
    reference: String,
    description: String,
    starterCode: String,
    answerCode: String,
    explanation: String,
    tests: List[TestCase]
)

final case class Chapter(number: Int, label: String, prefix: String, title: String, notes: String, problems: List[Problem])

/** 問題集の読み込み。
  *
  * {{{
  * problems/
  *   ch03/                    … 章 (ch + 2 桁の章番号)
  *     chapter.md             … front matter に title / notes (任意で label / prefix)
  *     02-arithmetic/         … 問題 (番号-名前)
  *       problem.md           … front matter (title / level / reference) + 問題文
  *       Main.java            … 解答欄の初期コード
  *       Answer.java          … 模範解答
  *       explanation.md       … 解説 (任意)
  *       tests/01.in          … 標準入力
  *       tests/01.out         … 期待する標準出力
  *       tests/01.args        … コマンドライン引数 (任意・1 行に 1 つ)
  * }}}
  */
final class ProblemRepository(val chapters: List[Chapter]):
  val problems: List[Problem]          = chapters.flatMap(_.problems)
  private val byId: Map[String, Problem] = problems.map(p => p.id -> p).toMap

  def find(id: String): Option[Problem] = byId.get(id)

  def chapterInfos: List[ChapterInfo] =
    chapters.map { c =>
      ChapterInfo(c.number, c.label, c.prefix, c.title, c.notes, c.problems.map(p => ProblemSummary(p.id, p.chapter, p.title, p.level)))
    }

  def detail(p: Problem): ProblemDetail =
    val index = problems.indexWhere(_.id == p.id)
    ProblemDetail(
      id = p.id,
      chapter = p.chapter,
      chapterLabel = p.chapterLabel,
      chapterTitle = p.chapterTitle,
      number = p.number,
      title = p.title,
      level = p.level,
      reference = p.reference,
      description = p.description,
      starterCode = p.starterCode,
      tests = p.tests,
      prevId = problems.lift(index - 1).map(_.id),
      nextId = problems.lift(index + 1).map(_.id)
    )

object ProblemRepository:
  private val ChapterDir = """ch(\d{2})""".r
  private val ProblemDir = """(\d{2})-[A-Za-z0-9_-]+""".r

  def load(root: Path): ProblemRepository =
    require(Files.isDirectory(root), s"問題ディレクトリが見つかりません: ${root.toAbsolutePath}")
    val chapters = listDirs(root).collect { case dir @ DirName(ChapterDir(num)) =>
      loadChapter(dir, num.toInt)
    }
    new ProblemRepository(chapters)

  private object DirName:
    def unapply(p: Path): Some[String] = Some(p.getFileName.toString)

  private def loadChapter(dir: Path, number: Int): Chapter =
    val (meta, _) = FrontMatter.parse(read(dir.resolve("chapter.md")))
    val title     = meta.getOrElse("title", s"第${number}章")
    val notes     = meta.getOrElse("notes", "")
    val label     = meta.getOrElse("label", s"第${number}章")
    val prefix    = meta.getOrElse("prefix", number.toString)
    val problems = listDirs(dir).collect { case pdir @ DirName(name @ ProblemDir(n)) =>
      loadProblem(pdir, s"${dir.getFileName}-$name", number, label, title, s"$prefix-${n.toInt}")
    }
    Chapter(number, label, prefix, title, notes, problems)

  private def loadProblem(dir: Path, id: String, chapter: Int, chapterLabel: String, chapterTitle: String, number: String): Problem =
    val (meta, body) = FrontMatter.parse(read(dir.resolve("problem.md")))
    def required(key: String) = meta.getOrElse(key, throw new IllegalArgumentException(s"$dir/problem.md に $key がありません"))
    Problem(
      id = id,
      chapter = chapter,
      chapterLabel = chapterLabel,
      chapterTitle = chapterTitle,
      number = number,
      title = required("title"),
      level = meta.get("level").flatMap(_.toIntOption).getOrElse(1),
      reference = meta.getOrElse("reference", ""),
      description = body.trim,
      starterCode = read(dir.resolve("Main.java")),
      answerCode = read(dir.resolve("Answer.java")),
      explanation = readOptional(dir.resolve("explanation.md")).trim,
      tests = loadTests(dir.resolve("tests"))
    )

  private def loadTests(dir: Path): List[TestCase] =
    if !Files.isDirectory(dir) then Nil
    else
      val names = Using.resource(Files.list(dir))(_.iterator.asScala.toList)
        .map(_.getFileName.toString)
        .filter(_.endsWith(".out"))
        .map(_.stripSuffix(".out"))
        .sorted
      names.map { n =>
        TestCase(
          name = n,
          stdin = readOptional(dir.resolve(s"$n.in")),
          args = readOptional(dir.resolve(s"$n.args")).linesIterator.filter(_.nonEmpty).toList,
          expected = read(dir.resolve(s"$n.out"))
        )
      }

  private def listDirs(dir: Path): List[Path] =
    Using.resource(Files.list(dir))(_.iterator.asScala.toList).filter(Files.isDirectory(_)).sortBy(_.getFileName.toString)

  private def read(p: Path): String =
    new String(Files.readAllBytes(p), StandardCharsets.UTF_8).replace("\r\n", "\n")

  private def readOptional(p: Path): String =
    if Files.exists(p) then read(p) else ""

/** `---` で囲まれた `key: value` 形式の先頭メタデータ */
object FrontMatter:
  def parse(text: String): (Map[String, String], String) =
    val lines = text.split("\n", -1).toList
    lines match
      case "---" :: rest =>
        val (header, tail) = rest.span(_ != "---")
        val meta = header.flatMap { line =>
          line.indexOf(':') match
            case -1 => None
            case i  => Some(line.take(i).trim -> line.drop(i + 1).trim)
        }.toMap
        (meta, tail.drop(1).mkString("\n"))
      case _ => (Map.empty, text)
