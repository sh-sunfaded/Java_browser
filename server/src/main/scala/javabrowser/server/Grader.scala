package javabrowser.server

import javabrowser.shared.*

/** 実行と採点 */
final class Grader(runner: JavaRunner):

  /** 自由実行: 1 回だけ実行する */
  def run(req: RunRequest): RunResponse =
    runner.withCompiled(req.code) { (compile, compiled) =>
      RunResponse(compile, compiled.map(c => runner.execute(c, req.stdin, req.args)))
    }

  /** 提出: 問題のテストケースをすべて実行して判定する */
  def submit(problem: Problem, code: String): SubmitResponse =
    runner.withCompiled(code) { (compile, compiled) =>
      val cases = compiled.toList.flatMap { c =>
        problem.tests.map { t =>
          val exec = runner.execute(c, t.stdin, t.args)
          val ok   = !exec.timedOut && exec.exitCode == 0 && OutputCompare.matches(t.expected, exec.stdout)
          CaseResult(t, ok, exec)
        }
      }
      SubmitResponse(compile, cases)
    }
