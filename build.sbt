// Java 問題集ブラウザ
//   shared : サーバ/クライアント共通のデータ型と JSON 変換 (JVM + JS)
//   server : JDK 標準の HttpServer + javax.tools でローカルにコンパイル・実行する (JVM)
//   client : Laminar による画面 (Scala.js)

ThisBuild / scalaVersion := "3.3.7" // Scala 3 LTS
ThisBuild / organization := "javabrowser"
ThisBuild / version      := "0.1.0"
ThisBuild / scalacOptions ++= Seq("-deprecation", "-feature", "-unchecked", "-encoding", "utf8")

val upickleVersion = "4.4.3"
val laminarVersion = "17.2.1"
val munitVersion   = "1.1.1"

lazy val shared = crossProject(JSPlatform, JVMPlatform)
  .crossType(CrossType.Pure)
  .in(file("shared"))
  .settings(
    libraryDependencies += "com.lihaoyi" %%% "upickle" % upickleVersion
  )

lazy val client = project
  .in(file("client"))
  .enablePlugins(ScalaJSPlugin)
  .dependsOn(shared.js)
  .settings(
    scalaJSUseMainModuleInitializer := true,
    scalaJSLinkerConfig ~= (_.withModuleKind(ModuleKind.NoModule)),
    libraryDependencies ++= Seq(
      "com.raquo"    %%% "laminar"     % laminarVersion,
      "org.scala-js" %%% "scalajs-dom" % "2.8.1"
    )
  )

// クライアントの JS をリンクし、サーバのリソース public/js/main.js としてコピーする
lazy val clientJs = taskKey[Seq[File]]("Scala.js の出力をサーバのリソースへ配置する")

lazy val server = project
  .in(file("server"))
  .dependsOn(shared.jvm)
  .settings(
    libraryDependencies += "org.scalameta" %% "munit" % munitVersion % Test,
    clientJs := {
      val report = (client / Compile / fullLinkJS).value
      val outDir = (client / Compile / fullLinkJS / scalaJSLinkerOutputDirectory).value
      val target = (Compile / resourceManaged).value / "public" / "js"
      IO.createDirectory(target)
      val main   = report.data.publicModules.find(_.moduleID == "main").getOrElse(sys.error("main module がありません"))
      val src    = outDir / main.jsFileName
      val dst    = target / "main.js"
      IO.copyFile(src, dst)
      val srcMap = main.sourceMapName.map(outDir / _).filter(_.exists())
      srcMap.foreach(m => IO.copyFile(m, target / m.getName))
      Seq(dst) ++ srcMap.map(m => target / m.getName)
    },
    Compile / resourceGenerators += clientJs.taskValue,
    run / fork := true,
    run / javaOptions ++= Seq("-Dfile.encoding=UTF-8", "-Dstdout.encoding=UTF-8"),
    Test / javaOptions ++= Seq("-Dfile.encoding=UTF-8", "-Dstdout.encoding=UTF-8"),
    run / baseDirectory := (ThisBuild / baseDirectory).value,
    run / connectInput := true,
    Test / fork := true,
    Test / baseDirectory := (ThisBuild / baseDirectory).value,
    Compile / mainClass := Some("javabrowser.server.Main"),
    // 配布用の実行可能 JAR (`sbt server/assembly`)
    assembly / assemblyJarName := "java-browser.jar",
    assembly / mainClass := Some("javabrowser.server.Main"),
    assembly / assemblyMergeStrategy := {
      case PathList("META-INF", "MANIFEST.MF")                    => MergeStrategy.discard
      case PathList("META-INF", xs @ _*) if xs.lastOption.exists(n => n.endsWith(".SF") || n.endsWith(".DSA") || n.endsWith(".RSA")) => MergeStrategy.discard
      case "module-info.class"                                    => MergeStrategy.discard
      case PathList("META-INF", "versions", _*)                   => MergeStrategy.first
      case _                                                      => MergeStrategy.first
    },
    assembly / test := {}
  )

lazy val root = project
  .in(file("."))
  .aggregate(shared.jvm, shared.js, client, server)
  .settings(publish / skip := true)
