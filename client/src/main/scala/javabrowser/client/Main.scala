package javabrowser.client

import com.raquo.laminar.api.L.*
import org.scalajs.dom

/** 画面の入口。URL のハッシュで画面を切り替える (#/ = 一覧, #/p/{id} = 問題) */
object Main:
  enum Route:
    case Home
    case Problem(id: String)

  private def parseRoute(hash: String): Route =
    hash.stripPrefix("#") match
      case s if s.startsWith("/p/") => Route.Problem(scala.scalajs.js.URIUtils.decodeURIComponent(s.drop(3)))
      case _                        => Route.Home

  def main(args: Array[String]): Unit =
    val route = Var(parseRoute(dom.window.location.hash))
    val app = div(
      cls := "app",
      windowEvents(_.onHashChange) --> { _ => route.set(parseRoute(dom.window.location.hash)) },
      headerTag(
        cls := "topbar",
        a(cls := "brand", href := "#/", "Java 問題集"),
        span(cls := "subtitle", "ブラウザで書いて、このパソコンの JDK でコンパイル・実行"),
        span(
          cls := "progress",
          child.text <-- Store.solved.signal.combineWith(HomePage.total.signal).map { (s, t) =>
            if t == 0 then "" else s"正解 ${s.size} / $t 問"
          }
        )
      ),
      child <-- route.signal.distinct.map {
        case Route.Home        => HomePage()
        case Route.Problem(id) => ProblemPage(id)
      }
    )
    renderOnDomContentLoaded(dom.document.getElementById("app"), app)

  def problemHref(id: String): String = "#/p/" + scala.scalajs.js.URIUtils.encodeURIComponent(id)
