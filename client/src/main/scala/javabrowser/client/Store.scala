package javabrowser.client

import com.raquo.laminar.api.L.*
import org.scalajs.dom

/** ブラウザの localStorage に解答コードと正解状況を保存する */
object Store:
  private val prefix = "javabrowser:"
  private def storage = dom.window.localStorage

  /** 正解済みの問題 ID (画面全体で共有) */
  val solved: Var[Set[String]] = Var(loadSolved())

  def code(id: String): Option[String] = Option(storage.getItem(s"${prefix}code:$id"))

  def saveCode(id: String, code: String): Unit = storage.setItem(s"${prefix}code:$id", code)

  def clearCode(id: String): Unit = storage.removeItem(s"${prefix}code:$id")

  def markSolved(id: String): Unit =
    solved.update(_ + id)
    storage.setItem(s"${prefix}solved", solved.now().toList.sorted.mkString("\n"))

  private def loadSolved(): Set[String] =
    Option(storage.getItem(s"${prefix}solved")).map(_.split("\n").filter(_.nonEmpty).toSet).getOrElse(Set.empty)
