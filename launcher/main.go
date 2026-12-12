// Java 問題集のランチャー。
// 同じフォルダの lib/java-browser.jar を、見つけた JDK で起動し、ブラウザを開く。
//
//	java-browser.exe [--port 8080] [--no-browser]
package main

import (
	"bufio"
	"flag"
	"fmt"
	"net"
	"os"
	"os/exec"
	"os/signal"
	"path/filepath"
	"regexp"
	"runtime"
	"strconv"
	"strings"
	"time"
)

const minJava = 17

func main() {
	port := flag.Int("port", 8080, "待ち受けポート (使用中なら次の空きポートを探す)")
	noBrowser := flag.Bool("no-browser", false, "ブラウザを自動で開かない")
	checkOnly := flag.Bool("check-java", false, "使える JDK があるかだけを確認して終了する (あれば 0、なければ 1)")
	flag.Parse()
	quiet = *checkOnly

	prepareConsole()

	exe, err := os.Executable()
	if err != nil {
		fail("実行ファイルの場所が分かりません: %v", err)
	}
	base := filepath.Dir(exe)
	jar := filepath.Join(base, "lib", "java-browser.jar")
	problems := filepath.Join(base, "problems")
	for _, p := range []string{jar, problems} {
		if _, err := os.Stat(p); err != nil {
			fail("必要なファイルが見つかりません: %s\n配布フォルダごと展開して、同じフォルダから起動してください。", p)
		}
	}

	java := findJava(base)
	if java == "" {
		fail("Java (JDK %d 以上) が見つかりません。\nJDK をインストールするか、環境変数 JAVA_HOME を設定してください。", minJava)
	}
	checkJDK(java)
	if *checkOnly {
		fmt.Println(java)
		return
	}

	p := freePort(*port)
	if p != *port {
		fmt.Printf("ポート %d は使用中のため、%d を使います。\n", *port, p)
	}

	cmd := exec.Command(java,
		"-Dfile.encoding=UTF-8", "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8",
		"-jar", jar, "--port", strconv.Itoa(p), "--problems", problems)
	cmd.Dir = base
	cmd.Stdin, cmd.Stdout, cmd.Stderr = os.Stdin, os.Stdout, os.Stderr
	if err := cmd.Start(); err != nil {
		fail("Java を起動できませんでした: %v", err)
	}

	sig := make(chan os.Signal, 1)
	signal.Notify(sig, os.Interrupt)
	go func() {
		<-sig
		_ = cmd.Process.Kill()
	}()

	url := fmt.Sprintf("http://localhost:%d/", p)
	if !*noBrowser {
		go func() {
			if waitPort(p, 30*time.Second) {
				openBrowser(url)
			}
		}()
	}

	if err := cmd.Wait(); err != nil {
		if ee, ok := err.(*exec.ExitError); ok {
			if ee.ExitCode() == -1 { // Ctrl+C などで停止
				return
			}
			fail("サーバが異常終了しました (終了コード %d)。", ee.ExitCode())
		}
		fail("サーバの実行中にエラーが発生しました: %v", err)
	}
}

// findJava は、同梱の jdk フォルダ、JAVA_HOME、PATH の順に java を探す。
func findJava(base string) string {
	name := "java"
	if runtime.GOOS == "windows" {
		name = "java.exe"
	}
	if c := filepath.Join(base, "jdk", "bin", name); fileExists(c) {
		return c
	}
	if home := os.Getenv("JAVA_HOME"); home != "" {
		if c := filepath.Join(home, "bin", name); fileExists(c) {
			return c
		}
	}
	if c, err := exec.LookPath("java"); err == nil {
		return c
	}
	return ""
}

func fileExists(p string) bool {
	_, err := os.Stat(p)
	return err == nil
}

var specVersion = regexp.MustCompile(`java\.specification\.version = (\d+)`)

// checkJDK は Java のバージョンと、コンパイラ (jdk.compiler) の有無を確認する。
func checkJDK(java string) {
	out, err := exec.Command(java, "-XshowSettings:properties", "-version").CombinedOutput()
	if err != nil {
		fail("%s を実行できませんでした: %v", java, err)
	}
	m := specVersion.FindSubmatch(out)
	if m == nil {
		fail("Java のバージョンを判定できませんでした: %s", java)
	}
	if v, _ := strconv.Atoi(string(m[1])); v < minJava {
		fail("Java %s が見つかりましたが、JDK %d 以上が必要です。", m[1], minJava)
	}
	mods, err := exec.Command(java, "--list-modules").Output()
	if err != nil || !strings.Contains(string(mods), "jdk.compiler") {
		fail("この Java にはコンパイラ (javac) が含まれていません (JRE です)。\nJDK をインストールしてください。")
	}
}

// freePort は start から順に、空いているポートを返す。
func freePort(start int) int {
	for p := start; p < start+20; p++ {
		l, err := net.Listen("tcp", fmt.Sprintf("127.0.0.1:%d", p))
		if err == nil {
			_ = l.Close()
			return p
		}
	}
	fail("空いているポートが見つかりません (%d〜%d)。--port で別のポートを指定してください。", start, start+19)
	return 0
}

func waitPort(port int, timeout time.Duration) bool {
	deadline := time.Now().Add(timeout)
	for time.Now().Before(deadline) {
		c, err := net.DialTimeout("tcp", fmt.Sprintf("127.0.0.1:%d", port), 300*time.Millisecond)
		if err == nil {
			_ = c.Close()
			return true
		}
		time.Sleep(200 * time.Millisecond)
	}
	return false
}

func openBrowser(url string) {
	var cmd *exec.Cmd
	switch runtime.GOOS {
	case "windows":
		cmd = exec.Command("rundll32", "url.dll,FileProtocolHandler", url)
	case "darwin":
		cmd = exec.Command("open", url)
	default:
		cmd = exec.Command("xdg-open", url)
	}
	_ = cmd.Start()
}

// quiet のときは Enter を待たずに終了する (--check-java 用)。
var quiet bool

// fail はエラーを表示し、ダブルクリック起動でも読めるよう Enter を待ってから終了する。
func fail(format string, a ...any) {
	fmt.Fprintf(os.Stderr, "\nエラー: "+format+"\n", a...)
	if quiet {
		os.Exit(1)
	}
	fmt.Fprint(os.Stderr, "\nEnter キーを押すと閉じます。")
	_, _ = bufio.NewReader(os.Stdin).ReadString('\n')
	os.Exit(1)
}
