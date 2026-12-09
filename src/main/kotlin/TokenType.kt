enum class TokenType {
    LEFT_PAREN,
    RIGHT_PAREN,
    LEFT_BRACE,
    RIGHT_BRACE,

    PLUS,
    MINUS,
    STAR,
    SLASH,

    EQUAL, EQUAL_EQUAL,
    BANG, BANG_EQUAL,
    LESS, LESS_EQUAL,
    GREATER, GREATER_EQUAL,

    COLON,
    COMMA,
    DOT,

    VAR,
    PRINT,
    IF,
    ELSE,
    WHILE,
    FOR,
    FUNCTION,
    RETURN,
    
    AND,

    OR,
    TRUE,
    FALSE,
    NULL,

    TOWER,
    WAVE,
    ENEMY,
    UPGRADE,
    ABILITY,
    PROJECTILE,
    MAP,

    NUMBER,
    IDENTIFIER,
    STRING,

    NEWLINE,
    EOF
}