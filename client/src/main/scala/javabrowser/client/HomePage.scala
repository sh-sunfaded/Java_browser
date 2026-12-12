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

  def levelLabel(level: Int): String = level match
    case 1 => "入門"
    case 2 => "基本"
    case _ => "応用"

  def apply(): HtmlElement =
    div(
      cls := "home",
      child <-- chapters.signal.map {
        case None              => div(cls := "loading", spinner, "問題を読み込んでいます…")
        case Some(Left(error)) => div(cls := "error-box", s"問題一覧を読み込めませんでした: $error (サーバが起動しているか確認してください)")
        case Some(Right(cs))   => div(intro(cs), cs.map(chapterCard))
      }
    )

  def spinner: HtmlElement = span(cls := "spinner")

  /** 使い方と全体の進捗 */
  private def intro(cs: List[ChapterInfo]): HtmlElement =
    val all = cs.flatMap(c => c.problems.zipWithIndex.map((p, i) => (c, p, i)))
    div(
      cls := "intro",
      h1("Java 問題集"),
      p(cls := "lead", "Java Silver (SE 11 / SE 17) の教材ノートに沿って、実際にコードを書いて動かしながら学ぶ問題集です。"),
      ol(
        cls := "steps",
        li(span(cls := "step-no", "1"), div(strong("問題を選ぶ"), p("下の一覧から、章の順に進めるのがおすすめです。"))),
        li(span(cls := "step-no", "2"), div(strong("コードを書く"), p("右側のエディタで Main クラスを完成させます。書いた内容は自動で保存されます。"))),
        li(span(cls := "step-no", "3"), div(strong("実行して確かめる"), p("「実行」で動きを確認し、「提出」で全テストケースを採点します。"))),
      ),
      div(
        cls := "overall",
        div(
          cls := "overall-text",
          child.text <-- Store.solved.signal.map(s => s"進捗: ${all.count(t => s.contains(t._2.id))} / ${all.size} 問 正解")
        ),
        progressBar(Store.solved.signal.map(s => ratio(all.count(t => s.contains(t._2.id)), all.size))),
        child <-- Store.solved.signal.map { s =>
          all.find(t => !s.contains(t._2.id)) match
            case Some((c, p, i)) =>
              a(cls := "btn primary big", href := Main.problemHref(p.id), s"続きから始める: ${c.number}-${i + 1} ${p.title} ›")
            case None if all.nonEmpty => div(cls := "all-done", "🎉 全問正解です！おつかれさまでした。")
            case None                 => emptyNode
        }
      ),
      div(
        cls := "legend",
        span("難易度: "),
        span(cls := "rank rank-1", "入門"), " ",
        span(cls := "rank rank-2", "基本"), " ",
        span(cls := "rank rank-3", "応用"), "　　",
        span("状態: "),
        statusBadge(ProblemStatus.NotStarted), " ", statusBadge(ProblemStatus.Attempted), " ", statusBadge(ProblemStatus.Solved)
      )
    )

  private def ratio(a: Int, b: Int): Double = if b == 0 then 0 else a.toDouble / b

  def progressBar(value: Signal[Double]): HtmlElement =
    div(cls := "bar", div(cls := "bar-fill", width <-- value.map(v => s"${(v * 100).round}%")))

  def statusBadge(s: ProblemStatus): HtmlElement = span(cls := s"badge ${s.cssClass}", s.label)

  private def chapterCard(c: ChapterInfo): HtmlElement =
    val ids = c.problems.map(_.id).toSet
    div(
      cls := "chapter",
      div(
        cls := "chapter-head",
        h2(span(cls := "chapter-no", s"第${c.number}章"), c.title),
        span(
          cls := "chapter-progress",
          child.text <-- Store.solved.signal.map(s => s"${(s & ids).size} / ${ids.size} 問 正解")
        )
      ),
      progressBar(Store.solved.signal.map(s => ratio((s & ids).size, ids.size))),
      if c.notes.nonEmpty then div(cls := "notes-ref", s"📖 参考: 教材ノート/${c.notes}") else emptyNode,
      ul(
        cls := "problem-list",
        c.problems.zipWithIndex.map { (p, i) =>
          li(
            a(
              href := Main.problemHref(p.id),
              span(cls := "pid", s"${c.number}-${i + 1}"),
              span(cls := "ptitle", p.title),
              span(cls := s"rank rank-${p.level}", levelLabel(p.level)),
              child <-- Store.statuses.map(f => statusBadge(f(p.id))),
              span(cls := "go", "›")
            )
          )
        }
      )
    )
