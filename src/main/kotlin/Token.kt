class Token(
    val type: TokenType,
    val lexeme: String,
    val literal: Any?,
    val line: Int
) {
    override fun toString(): String {
        // show newline as '\n' so tokens print as one line
        val shown = if (type == TokenType.NEWLINE) "\\n" else lexeme
        return "Token(type=$type, lexeme=$shown, literal=$literal, line=$line)"
    }
}