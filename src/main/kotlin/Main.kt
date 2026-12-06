
import java.io.File

fun main(args: Array<String>) {
    if (args.isEmpty()) {
        val evaluator = Evaluator()
        val pending = StringBuilder()

        while (true) {
            // "." means a block is still open
            print(if (pending.isEmpty()) "> " else ". ")

            val line = readLine() ?: break

            if (pending.isEmpty() && line.isBlank()) {
                continue
            }

            pending.append(line).append('\n')

            val scanner = Scanner(pending.toString())
            val tokens = scanner.scanTokens()

            if (scanner.hadError) {
                pending.clear()
                continue
            }
            
            // keep reading lines until every "{" is closed
            val openBlocks = tokens.count { it.type == TokenType.LEFT_BRACE } -
                    tokens.count { it.type == TokenType.RIGHT_BRACE }

            if (openBlocks > 0) {
                continue
            }

            pending.clear()

            val parser = Parser(tokens)
            val statements = parser.parse()

            // the errors were already reported, skip this input but keep the REPL running
            if (parser.hadError) {
                continue
            }

            for (statement in statements) {
                try {
                    val result = evaluator.execute(statement)

                    if (statement is Stmt.Expression) {
                        println(evaluator.stringify(result))
                    }
                } catch (error: EvaluationError) {
                    System.err.println(
                        "[line ${error.line}] RuntimeError: ${error.message}"
                    )
                }
            }
        }

        return
    }

    val mode: String
    val path: String

    // Check if a mode is specified.
    if (args[0] == "--tokenize" ||
        args[0] == "--parse" ||
        args[0] == "--eval"
    ) {
        if (args.size < 2) {
            println("Usage: ./run ${args[0]} <path>")
            return
        }
        // runs when flag is specified
        mode = args[0]
        path = args[1]
    } else {
        // when flag isn't specified, use default
        mode = "default"
        path = args[0]
    }

    val source = File(path).readText()

    val scanner = Scanner(source)
    val tokens = scanner.scanTokens()

    when (mode) {
        // --tokenize prints the tokens.
        "--tokenize" -> {
            for (token in tokens) {
                println(token)
            }

            if (scanner.hadError) {
                kotlin.system.exitProcess(65)
            }
        }

        // --parse prints the AST representation of each expression.
        "--parse" -> {
            val parser = Parser(tokens)
            val statements = parser.parse()
            val printer = AstPrinter()

            // parse even after a lexical error, so syntax errors are reported too
            if (scanner.hadError || parser.hadError) {
                kotlin.system.exitProcess(65)
            }

            for (statement in statements) {
                if (statement is Stmt.Expression) {
                    println(printer.print(statement.expression))
                }
            }
        }

        // --eval evaluates each expression and prints its result.
        // default runs the program and only outputs print statements
        "default", "--eval" -> {
            if (scanner.hadError) {
                kotlin.system.exitProcess(65)
            }

            val parser = Parser(tokens)
            val statements = parser.parse()
            val evaluator = Evaluator()

            // report every lexical and syntax error first, and run nothing if there were any
            if (scanner.hadError || parser.hadError) {
                kotlin.system.exitProcess(65)
            }

            for (statement in statements) {
                try {
                    val result = evaluator.execute(statement)

                    if (mode == "--eval" && statement is Stmt.Expression) {
                        println(evaluator.stringify(result))
                    }
                } catch (error: EvaluationError) {
                    System.err.println(
                        "[line ${error.line}] RuntimeError: ${error.message}"
                    )
                    kotlin.system.exitProcess(70)
                }
            }
        }
    }
}
