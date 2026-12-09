class Parser(private val tokens: List<Token>) {
    private var current = 0
    private var functionDepth = 0

    // true once any syntax error has been reported, the caller just decides what to
    // do about it, file modes exit with 65, the REPL just skips that input
    var hadError = false
        private set
    private class ParseError : RuntimeException()

    fun parse(): List<Stmt> {
        val statements = mutableListOf<Stmt>()

        while (true) {
            // skip all blank lines
            skipBlankLines()
            if (isAtEnd()) break

            // catches '}' with no matching '{'
            if (check(TokenType.RIGHT_BRACE)) {
                error(advance(), "Unexpected '}' without a matching '{'.")
                continue
            }

            declaration()?.let { statements.add(it) }
        }

        return statements
    }

    // declaration -> functionDeclaration | varDeclaration | statement ;
    // catches syntax errors, returns null for statements with an error
    private fun declaration(): Stmt? {
        return try {
            when {
                match(TokenType.FUNCTION) -> functionDeclaration()
                match(TokenType.VAR) -> varDeclaration()
                else -> statement()
            }
        } catch (error: ParseError) {
            synchronize()
            null
        }
    }

    // functionDeclaration -> "function" IDENTIFIER "(" parameters? ")" "{" block "}" ;
    private fun functionDeclaration(): Stmt.Function {
        val name = consume(TokenType.IDENTIFIER, "Expect function name.")
        consume(TokenType.LEFT_PAREN, "Expect '(' after function name.")

        val parameters = mutableListOf<Token>()
        if (!check(TokenType.RIGHT_PAREN)) {
            do {
                parameters.add(consume(TokenType.IDENTIFIER, "Expect parameter name."))
            } while (match(TokenType.COMMA))
        }

        consume(TokenType.RIGHT_PAREN, "Expect ')' after parameters.")
        consume(TokenType.LEFT_BRACE, "Expect '{' before function body.")

        functionDepth++
        val body = try {
            block()
        } finally {
            functionDepth--
        }

        return Stmt.Function(name, parameters, body)
    }

    // varDeclaration -> "var" IDENTIFIER ( "=" expression )? NEWLINE ;
    private fun varDeclaration(): Stmt {
        val binding = varBinding()
        endOfStatement("Expect newline after variable declaration.")
        return binding
    }

    // the part of a var declaration before its end, shared with the for initializer
    private fun varBinding(): Stmt.Var {
        val name = consume(TokenType.IDENTIFIER, "Expect variable name.")

        val initializer = if (match(TokenType.EQUAL)) {
            expression()
        } else {
            null
        }

        return Stmt.Var(name, initializer)
    }

    // statement -> printStatement | whileStatement | ifStatement | blockStatement | forStatement | expressionStatement ;
    private fun statement(): Stmt {
        if (match(TokenType.PRINT)) return printStatement()
        if (match(TokenType.RETURN)) return returnStatement()
        if (match(TokenType.WHILE)) return whileStatement()
        if (match(TokenType.IF)) return ifStatement()
        if (match(TokenType.LEFT_BRACE)) return blockStatement()
        if (match(TokenType.FOR)) return forStatement()

        return expressionStatement()
    }

    // ifStatement -> "if" "(" expression ")" NEWLINE* statement ( NEWLINE* "else" NEWLINE* statement )? ;
    // the else binds to the nearest if, because the innermost ifStatement() call looks for it first
    private fun ifStatement(): Stmt {
        val keyword = previous()
        consume(TokenType.LEFT_PAREN, "Expect '(' after 'if'.")
        val condition = expression()
        consume(TokenType.RIGHT_PAREN, "Expect ')' after if condition.")

        skipBlankLines()
        val thenBranch = statement()

        // else can be on the same line as the then branch or on a later line
        skipBlankLines()
        val elseBranch = if (match(TokenType.ELSE)) {
            skipBlankLines()
            statement()
        } else {
            null
        }

        return Stmt.If(keyword, condition, thenBranch, elseBranch)
    }

    // whileStatement -> "while" "(" expression ")" NEWLINE* statement ;
    private fun whileStatement(): Stmt {
        val keyword = previous()
        consume(TokenType.LEFT_PAREN, "Expect '(' after 'while'.")
        val condition = expression()
        consume(TokenType.RIGHT_PAREN, "Expect ')' after while condition.")

        skipBlankLines()
        val body = statement()

        return Stmt.While(keyword, condition, body)
    }

    // forStatement -> "for" "(" forInit? "," expression? "," expression? ")" NEWLINE* statement ;
    // forInit -> "var" IDENTIFIER ( "=" expression )? | expression ;
    // there is no Stmt.For. the loop is rewritten into:
    //   { initializer   while (condition) { body   increment } }
    // the outer block keeps the loop variable from leaking out of the loop
    private fun forStatement(): Stmt {
        val keyword = previous()
        consume(TokenType.LEFT_PAREN, "Expect '(' after 'for'.")

        val initializer = when {
            check(TokenType.COMMA) -> null
            match(TokenType.VAR) -> varBinding()
            else -> Stmt.Expression(expression())
        }
        consume(TokenType.COMMA, "Expect ',' after loop initializer.")

        val condition = if (!check(TokenType.COMMA)) expression() else null
        consume(TokenType.COMMA, "Expect ',' after loop condition.")

        val increment = if (!check(TokenType.RIGHT_PAREN)) expression() else null
        consume(TokenType.RIGHT_PAREN, "Expect ')' after for clauses.")

        skipBlankLines()
        var body = statement()

        if (increment != null) {
            body = Stmt.Block(listOf(body, Stmt.Expression(increment)))
        }

        // a missing condition means the loop runs forever
        body = Stmt.While(keyword, condition ?: Expr.Literal(true), body)

        if (initializer != null) {
            body = Stmt.Block(listOf(initializer, body))
        }

        return body
    }

    // blockStatement -> block NEWLINE ;
    private fun blockStatement(): Stmt {
        val statements = block()
        endOfStatement("Expect newline after block.")
        return Stmt.Block(statements)
    }

    // block -> "{" NEWLINE* ( declaration NEWLINE* )* "}" ;
    // parses the declarations up to and including the closing "}"
    private fun block(): List<Stmt> {
        val statements = mutableListOf<Stmt>()


        skipBlankLines()

        // the isAtEnd() check stops an unclosed "{" from looping forever
        // at EOF the loop ends and consume() reports the missing "}"
        while (!check(TokenType.RIGHT_BRACE) && !isAtEnd()) {
            declaration()?.let { statements.add(it) }
            skipBlankLines()
        }

        consume(TokenType.RIGHT_BRACE, "Expect '}' after block.")
        return statements
    }

    // returnStatement -> "return" expression? NEWLINE ;
    private fun returnStatement(): Stmt.Return {
        val keyword = previous()

        if (functionDepth == 0) {
            throw error(keyword, "Can't return from top-level code.")
        }

        val value = if (check(TokenType.NEWLINE) || check(TokenType.RIGHT_BRACE) || isAtEnd()) {
            null
        } else {
            expression()
        }

        endOfStatement("Expect newline after return value.")
        return Stmt.Return(keyword, value)
    }

    // printStatement -> "print" expression NEWLINE ;
    private fun printStatement(): Stmt {
        val value = expression()
        endOfStatement("Expect newline after value.")
        return Stmt.Print(value)
    }

    // expressionStatement -> expression NEWLINE ;
    private fun expressionStatement(): Stmt {
        val expr = expression()
        endOfStatement("Expect newline after expression.")
        return Stmt.Expression(expr)
    }

    // expression -> assignment ;
    private fun expression(): Expr {
        return assignment()
    }

    // assignment -> IDENTIFIER "=" assignment | logicOr ;
    private fun assignment(): Expr {
        val expr = logicOr()

        if (match(TokenType.EQUAL)) {
            val equals = previous()
            val value = assignment()

            if (expr is Expr.Variable) {
                return Expr.Assign(expr.name, value)
            }

            throw error(equals, "Invalid assignment target.")
        }

        return expr
    }

    // logicOr -> logicAnd ( "or" logicAnd )* ;
    private fun logicOr(): Expr {
        var expr = logicAnd()

        while (match(TokenType.OR)) {
            val operator = previous()
            val right = logicAnd()
            expr = Expr.Logical(expr, operator, right)
        }

        return expr
    }

    // logicAnd -> equality ( "and" equality )* ;
    private fun logicAnd(): Expr {
        var expr = equality()

        while (match(TokenType.AND)) {
            val operator = previous()
            val right = equality()
            expr = Expr.Logical(expr, operator, right)
        }

        return expr
    }

    // equality -> comparison ( ("!=" | "==") comparison )* ;
    private fun equality(): Expr {
        var expr = comparison()

        while (match(TokenType.BANG_EQUAL, TokenType.EQUAL_EQUAL)) {
            val operator = previous()
            val right = comparison()
            expr = Expr.Binary(expr, operator, right)
        }

        return expr
    }

    // comparison -> term ( (">" | ">=" | "<" | "<=") term )* ;
    private fun comparison(): Expr {
        var expr = term()

        while (match(
                TokenType.GREATER,
                TokenType.GREATER_EQUAL,
                TokenType.LESS,
                TokenType.LESS_EQUAL
            )) {
            val operator = previous()
            val right = term()
            expr = Expr.Binary(expr, operator, right)
        }

        return expr
    }

    // term -> factor ( ("+" | "-") factor )* ;
    private fun term(): Expr {
        var expr = factor()

        while (match(TokenType.MINUS, TokenType.PLUS)) {
            val operator = previous()
            val right = factor()
            expr = Expr.Binary(expr, operator, right)
        }

        return expr
    }

    // factor -> unary ( ("*" | "/") unary )* ;
    private fun factor(): Expr {
        var expr = unary()

        while (match(TokenType.SLASH, TokenType.STAR)) {
            val operator = previous()
            val right = unary()
            expr = Expr.Binary(expr, operator, right)
        }

        return expr
    }

    // unary -> ("!" | "-") unary | call ;
    private fun unary(): Expr {
        if (match(TokenType.BANG, TokenType.MINUS)) {
            val operator = previous()
            val right = unary()
            return Expr.Unary(operator, right)
        }

        return call()
    }

    // call -> primary ( "(" arguments? ")" )* ;
    // a call is "(" applied to whatever came before it, so f()() and (g)(1) also parse
    private fun call(): Expr {
        var expr = primary()

        while (match(TokenType.LEFT_PAREN)) {
            expr = finishCall(expr)
        }

        return expr
    }

    // arguments -> expression ( "," expression )* ;
    // the "(" was already matched by call()
    private fun finishCall(callee: Expr): Expr {
        val arguments = mutableListOf<Expr>()

        if (!check(TokenType.RIGHT_PAREN)) {
            do {
                arguments.add(expression())
            } while (match(TokenType.COMMA))
        }

        // the ")" token is kept so call errors can report its line
        val paren = consume(TokenType.RIGHT_PAREN, "Expect ')' after arguments.")

        return Expr.Call(callee, paren, arguments)
    }

    // primary -> NUMBER | STRING | IDENTIFIER | "true" | "false" | "(" expression ")" ;
    private fun primary(): Expr {
        if (match(TokenType.FALSE)) return Expr.Literal(false)
        if (match(TokenType.TRUE)) return Expr.Literal(true)
        if (match(TokenType.NULL)) return Expr.Literal(null)


        if (match(TokenType.NUMBER, TokenType.STRING)) {
            return Expr.Literal(previous().literal)
        }

        if (match(TokenType.IDENTIFIER)) {
            return Expr.Variable(previous())
        }

        if (match(TokenType.LEFT_PAREN)) {
            val expr = expression()
            consume(TokenType.RIGHT_PAREN, "Expect ')' after expression.")
            return Expr.Grouping(expr)
        }

        throw error(peek(), "Expect expression.")
    }

    // statements end at newline, eof, right before the '}' that closes its block,
    // or right before an 'else' (so "if (x) print 1 else print 2" works on one line)
    private fun endOfStatement(message: String) {
        if (match(TokenType.NEWLINE)) return
        if (isAtEnd()) return
        if (check(TokenType.RIGHT_BRACE)) return
        if (check(TokenType.ELSE)) return

        throw error(peek(), message)
    }
    // Helpers & Error Handling

    private fun peek(): Token = tokens[current]

    private fun previous(): Token = tokens[current - 1]

    private fun advance(): Token {
        if (!isAtEnd()) current++
        return previous()
    }

    private fun check(type: TokenType): Boolean {
        if (isAtEnd()) return false
        return peek().type == type
    }

    private fun match(vararg types: TokenType): Boolean {
        for (type in types) {
            if (check(type)) {
                advance()
                return true
            }
        }
        return false
    }

    private fun consume(type: TokenType, message: String): Token {
        if (check(type)) return advance()
        throw error(peek(), message)
    }

    private fun isAtEnd(): Boolean = peek().type == TokenType.EOF

    private fun error(token: Token, message: String): ParseError {
        hadError = true
        if (token.type == TokenType.EOF) {
            System.err.println("[line ${token.line}] Error at end: $message")
        } else if (token.type == TokenType.NEWLINE) {
            // a NEWLINE's lexeme is a real line break, printing it would split the message
            System.err.println("[line ${token.line}] Error at end of line: $message")
        } else {
            System.err.println("[line ${token.line}] Error at '${token.lexeme}': $message")
        }
        return ParseError()
    }

    private fun skipBlankLines() {
        while (match(TokenType.NEWLINE)) {
            // match() already consumed the NEWLINE; nothing else to do.
        }
    }

    // after a syntax error, skips the rest of the statement
    private fun synchronize() {
        while (!isAtEnd()) {
            // leave a "}" for the block() that owns it
            if (check(TokenType.RIGHT_BRACE)) return

            // a newline ends the broken statement, continue on the next line
            if (advance().type == TokenType.NEWLINE) return

        }
    }
}