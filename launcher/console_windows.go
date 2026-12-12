//go:build windows

package main

import "syscall"

// prepareConsole はコンソールの出力コードページを UTF-8 にして、日本語を文字化けさせない。
func prepareConsole() {
	k32 := syscall.NewLazyDLL("kernel32.dll")
	_, _, _ = k32.NewProc("SetConsoleOutputCP").Call(65001)
	_, _, _ = k32.NewProc("SetConsoleCP").Call(65001)
}
