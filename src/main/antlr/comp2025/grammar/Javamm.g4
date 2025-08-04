grammar Javamm;

@header {
    package pt.up.fe.comp2025;
}

CLASS : 'class' ;
INT : 'int' ;
PUBLIC : 'public' ;
RETURN : 'return' ;
BOOLEAN : 'boolean' ;
STRING : 'String' ;
STATIC : 'static';
VOID : 'void';

INTEGER : [1-9][0-9]* | [0] ;

COMMENT_LINE : '//' ~[\r\n]* -> skip ;
COMMENT_BLOCK : '/*' .*? '*/' -> skip ;


WS : [ \t\n\r\f]+ -> skip ;

ID :  [a-zA-Z_$]+ [a-zA-Z_0-9$]* ;
program : (importDecl)* classNode=classDecl EOF;

importDecl : 'import' name=ID (sub)* ';';

sub : '.' subImport=ID  ;

classDecl : 'class' name=ID ( 'extends' superclass=ID )? '{' ( varDecl )* ( methodDecl )*'}' ;

varDecl
    : typeNode=type name=ID ';'
    | typeNode=type name=ID '=' expr ';'
    ;


methodDecl locals[boolean isPublic=false, boolean isStatic=false]
    : (PUBLIC {$isPublic=true;})?
      (STATIC {$isStatic=true;})?  // Permite 'static' em qualquer método
      type name=ID '(' ( param ( ',' param )* )? ')' '{' ( varDecl )* ( stmt )* (comments)* '}';

//O mesmo pode ser feito para 'main' -> ID; e na fase semântica validamos a função main
comments
    : COMMENT_LINE                                      # CommentStmt
    | COMMENT_BLOCK                                     # CommentStmt
    ;
type
    : 'int' '[' ']'             #ArrayType
    | INT '...'                 #VarargsType
    | BOOLEAN                   #BooleanType
    | INT                       #IntType
    | className=ID              #ClassType
    | STRING                    #StringType
    | STRING '[' ']'            #StringArrayType
    | STRING '...'              #StringVarargsType
    | VOID                      #VoidType
    ;


stmt

    : name=ID '[' expr ']' '=' expr ';'                 # ArrayAssignStmt
    | name=ID '=' exp=expr';'                           # AssignmentStmt
    | RETURN exp=expr ';'                               # ReturnStmt
    | '{' (varDecl)* (stmt)* '}'                        # BracketStmt
    | 'if' '(' expr ')' stmt ('else' stmt)?             # IfStmt
    | 'while' '('expr')' stmt                           # WhileStmt
    | expr ';'                                          # ExprStmt
    | expr '=' expr ';'                                 # EqualStmt
    ;


expr
    : '-' expr                                            # NegativeIntegerExpr
    | '!' expr                                            # NegationExpr
    | arrayName=expr '[' arrayIndex=expr ']'              # ArrayAccessExpr
    | exp=expr '.' methodName=ID '(' ( expr ( ',' expr )* )? ')'    # MethodCallExpr
    | methodName=ID '(' ( expr ( ',' expr )* )? ')'                 # SimpleMethodCallExpr
    | expr '.' field=ID                                   # FieldAccessExpr
    | '(' exp=expr ')'                                        # ParenthesizedExpr
    | 'new' 'int' '[' arrayIndex=expr ']'                 # NewArrayExpr
    | 'new' object=ID '(' ')'                             # NewObjectExpr
    | '[' ( expr ( ',' expr )* )? ']'                     # ArrayLiteralExpr
    | value=INTEGER                                       # IntLiteralExpr
    | value='true'                                        # BooleanExpr
    | value='false'                                       # BooleanExpr
    | name=ID                                             # IdentifierExpr
    | 'this'                                              # ThisExpr
    | expr op=('*' | '/') expr                            # BinaryOpExpr
    | expr op=('+' | '-') expr                            # BinaryOpExpr
    | expr op=('==' | '!=') expr                          # BinaryOpExpr
    | expr op=('<' | '<=' | '>' | '>=') expr              # BinaryOpExpr
    | expr op=('&&' | '||') expr                          # LogicalExpr
    | expr '.' ID                                         # LengthAccessExpr;

param
    : typeNode=type name=ID;








