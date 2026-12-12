package javabrowser.client

import com.raquo.laminar.api.L.*
import scala.concurrent.ExecutionContext.Implicits.global
import scala.util.{Failure, Success}

import javabrowser.shared.*

/** 章ごとの問題一覧 */
object HomePage:
  /** 全問題数 (ヘッダの進捗表示用) */
  val total: Var[Int] = Var(0)

  private val chapters: Var[Option[Either[String, List[ChapterInfo]]]] = Var(None)

  private def load(): Unit =
    Api.chapters().onComplete {
      case Success(cs) =>
        chapters.set(Some(Right(cs)))
        total.set(cs.map(_.problems.size).sum)
      case Failure(e) => chapters.set(Some(Left(e.getMessage)))
    }
  load()

  def apply(): HtmlElement =
    div(
      cls := "home",
      div(
        cls := "intro",
        p("Java Silver (SE 11 / SE 17) の教材ノートに沿った、手を動かす問題集です。"),
        p(
          "問題を選び、右のエディタで ",
          code("Main"),
          " クラスを完成させてください。「実行」で自由に動かし、「提出」で全テストケースを採点します。",
          "コンパイルと実行はこのパソコン上の JDK で行います。"
        )
      ),
      child <-- chapters.signal.map {
        case None              => div(cls := "loading", "読み込み中…")
        case Some(Left(error)) => div(cls := "error-box", s"問題一覧を読み込めませんでした: $error")
        case Some(Right(cs))   => div(cs.map(chapterCard))
      }
    )

  private def chapterCard(c: ChapterInfo): HtmlElement =
    val ids = c.problems.map(_.id).toSet
    div(
      cls := "chapter",
      div(
        cls := "chapter-head",
        h2(s"第${c.number}章 ${c.title}"),
        span(
          cls := "chapter-progress",
          child.text <-- Store.solved.signal.map(s => s"${(s & ids).size} / ${ids.size}")
        )
      ),
      if c.notes.nonEmpty then div(cls := "notes-ref", s"参考: 教材ノート/${c.notes}") else emptyNode,
      ul(
        cls := "problem-list",
        c.problems.zipWithIndex.map { (p, i) =>
          li(
            a(
              href := Main.problemHref(p.id),
              span(
                cls := "mark",
                child.text <-- Store.solved.signal.map(s => if s.contains(p.id) then "✔" else "・"),
                cls("solved") <-- Store.solved.signal.map(_.contains(p.id))
              ),
              span(cls := "pid", s"${c.number}-${i + 1}"),
              span(cls := "ptitle", p.title),
              span(cls := "level", "★" * p.level)
            )
          )
        }
      )
    )
