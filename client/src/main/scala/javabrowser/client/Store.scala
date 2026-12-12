package javabrowser.client

import com.raquo.laminar.api.L.*
import org.scalajs.dom

/** 問題ごとの状態 */
enum ProblemStatus:
  case NotStarted, Attempted, Solved

  def label: String = this match
    case NotStarted => "未着手"
    case Attempted  => "挑戦中"
    case Solved     => "正解"

  def cssClass: String = this match
    case NotStarted => "status-new"
    case Attempted  => "status-try"
    case Solved     => "status-ok"

/** ブラウザの localStorage に解答コードと正解状況を保存する */
object Store:
  private val prefix     = "javabrowser:"
  private val codePrefix = s"${prefix}code:"
  private def storage    = dom.window.localStorage

  /** 正解済みの問題 ID (画面全体で共有) */
  val solved: Var[Set[String]] = Var(loadSolved())

  /** コードを書きかけている問題 ID */
  val attempted: Var[Set[String]] = Var(loadAttempted())

  /** 正解・挑戦中の状態をまとめたシグナル */
  val statuses: Signal[String => ProblemStatus] =
    solved.signal.combineWith(attempted.signal).map { (s, a) => id =>
      if s.contains(id) then ProblemStatus.Solved
      else if a.contains(id) then ProblemStatus.Attempted
      else ProblemStatus.NotStarted
    }

  def code(id: String): Option[String] = Option(storage.getItem(codePrefix + id))

  def saveCode(id: String, code: String): Unit =
    storage.setItem(codePrefix + id, code)
    attempted.update(_ + id)

  def clearCode(id: String): Unit =
    storage.removeItem(codePrefix + id)
    attempted.update(_ - id)

  def markSolved(id: String): Unit =
    solved.update(_ + id)
    storage.setItem(s"${prefix}solved", solved.now().toList.sorted.mkString("\n"))

  private def loadSolved(): Set[String] =
    Option(storage.getItem(s"${prefix}solved")).map(_.split("\n").filter(_.nonEmpty).toSet).getOrElse(Set.empty)

  private def loadAttempted(): Set[String] =
    (0 until storage.length).flatMap(i => Option(storage.key(i))).collect {
      case k if k.startsWith(codePrefix) => k.drop(codePrefix.length)
    }.toSet

/** エディタの表示設定 (文字サイズ・配色) */
object Prefs:
  private def storage = dom.window.localStorage
  private val key     = "javabrowser:pref:"

  val fontSize: Var[Int]     = Var(Option(storage.getItem(key + "fontSize")).flatMap(_.toIntOption).getOrElse(14))
  val darkTheme: Var[Boolean] = Var(Option(storage.getItem(key + "theme")).forall(_ == "dark"))

  def setFontSize(n: Int): Unit =
    fontSize.set(n)
    storage.setItem(key + "fontSize", n.toString)

  def setDark(b: Boolean): Unit =
    darkTheme.set(b)
    storage.setItem(key + "theme", if b then "dark" else "light")
