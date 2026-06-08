package io.github.gt86love;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.math.BigInteger;

public class App {
    public static List<String> tokens = new ArrayList<>();
    public static Environment env = new Environment(null);
    public static Map<String, Integer> functions = new HashMap<>(); 
    public static Map<String, String> functionParams = new HashMap<>(); 
    public static Stack<Integer> callStack = new Stack<>(); 
    public static int pos = 0;

    private static final Set<String> TYPES = new HashSet<>(Arrays.asList(
        "string", "int", "short", "long", "longlong", "uint", "ushort", "ulong", "ulonglong", "boolean", "list", "hash", "double"
    ));

    public static Variable getVariable(String name) { return env.get(name); }
    public static void setVariable(String name, Variable v) { env.put(name, v); }

    public static Variable createVariable(String ident, String text, String type) {
        if (text == null) text = "";
        text = text.replace("\"", "").trim();
        try {
            switch (type) {
                case "short":     return new ShortVariable(ident, text);
                case "ushort":    return new UShortVariable(ident, text);
                case "int":       return new IntVariable(ident, text);
                case "uint":      return new UIntVariable(ident, text);
                case "long", "longlong": return new LongVariable(ident, text, type);
                case "ulong", "ulonglong": return new ULongVariable(ident, text, type);
                case "double":    return new DoubleVariable(ident, text);
                case "boolean":   return new BooleanVariable(ident, text);
                case "list":      return new ListVariable(ident, text);
                case "hash":      return new HashVariable(ident, text);
                default:          return new StringVariable(ident, text);
            }
        } catch (Exception e) { return new IntVariable(ident, "0"); }
    }

    public static void main(String[] args) {
        System.setProperty("file.encoding", "UTF-8");
        if (args.length == 0) return;
        String mainFilePath = null;
        for (String arg : args) { if (!arg.startsWith("--link:")) mainFilePath = arg; }
        if (mainFilePath == null) return;
        
        try {
            if (Files.exists(Paths.get(mainFilePath))) {
                String sourceCode = Files.readString(Paths.get(mainFilePath)).replaceAll("//.*", "");
                tokenize(sourceCode, tokens);
            }
        } catch (IOException e) { return; }
        
        // 先行スキャン（関数登録）
        pos = 0;
        while (pos < tokens.size()) {
            if (tokens.get(pos).equals("fn")) {
                pos++; String fName = tokens.get(pos++); 
                if (pos < tokens.size() && tokens.get(pos).equals("(")) pos++;
                String pName = (pos < tokens.size() && !tokens.get(pos).equals(")")) ? tokens.get(pos++) : "";
                if (pos < tokens.size() && tokens.get(pos).equals(")")) pos++;
                if (pos < tokens.size() && tokens.get(pos).equals("{")) pos++;
                functions.put(fName, pos); functionParams.put(fName, pName); skipBlock();
            } else pos++;
        }
        
        // 🌟【再設計】GUIによるメインスレッドの常駐ブロックを全廃し、 evaluate() 終了と同時に光の速さで駆け抜ける設計へ！
        pos = 0;
        List<AST> programStatements = new ArrayList<>();
        while (pos < tokens.size()) {
            AST stmt = parseStatement();
            if (stmt != null) programStatements.add(stmt);
        }
        
        BlockNode rootProgram = new BlockNode(programStatements);
        rootProgram.evaluate();
    }

    private static void tokenize(String input, List<String> targetList) {
        Pattern pattern = Pattern.compile("\"[^\"]*\"|==|!=|>=|<=|>>|[\\[\\](){}=.+\\-<>!;]|-?\\d+|[^\\s\\[\\](){}=.+\\-<>!;]+");
        Matcher matcher = pattern.matcher(input);
        while (matcher.find()) targetList.add(matcher.group());
    }

    private static AST parseStatement() {
        if (pos >= tokens.size()) return null;
        String now = tokens.get(pos);

        if (now.equals("fn")) {
            pos++; pos++; 
            if (pos < tokens.size() && tokens.get(pos).equals("(")) pos++;
            if (pos < tokens.size() && !tokens.get(pos).equals(")")) pos++; 
            if (pos < tokens.size() && tokens.get(pos).equals(")")) pos++;
            if (pos < tokens.size() && tokens.get(pos).equals("{")) pos++;
            skipBlock(); return null;
        }

        pos++; 
        if (now.equals(";")) return null;

        if (now.equals("if")) {
            List<AST> conditions = new ArrayList<>(); List<AST> bodies = new ArrayList<>();
            if (tokens.get(pos).equals("(")) pos++; conditions.add(parseExpression()); if (tokens.get(pos).equals(")")) pos++; if (tokens.get(pos).equals("{")) pos++;
            List<AST> ifBody = new ArrayList<>();
            while (pos < tokens.size() && !tokens.get(pos).equals("}")) { AST s = parseStatement(); if (s != null) ifBody.add(s); }
            if (tokens.get(pos).equals("}")) pos++; bodies.add(new BlockNode(ifBody));

            while (pos < tokens.size() && (tokens.get(pos).equals("elif") || tokens.get(pos).equals("else"))) {
                String nextType = tokens.get(pos++);
                if (nextType.equals("elif")) {
                    if (tokens.get(pos).equals("(")) pos++; conditions.add(parseExpression()); if (tokens.get(pos).equals(")")) pos++; if (tokens.get(pos).equals("{")) pos++;
                    List<AST> elifBody = new ArrayList<>();
                    while (pos < tokens.size() && !tokens.get(pos).equals("}")) { AST s = parseStatement(); if (s != null) elifBody.add(s); }
                    if (tokens.get(pos).equals("}")) pos++; bodies.add(new BlockNode(elifBody));
                } else if (nextType.equals("else")) {
                    conditions.add(new LiteralNode(true)); if (tokens.get(pos).equals("{")) pos++;
                    List<AST> elseBody = new ArrayList<>();
                    while (pos < tokens.size() && !tokens.get(pos).equals("}")) { AST s = parseStatement(); if (s != null) elseBody.add(s); }
                    if (tokens.get(pos).equals("}")) pos++; bodies.add(new BlockNode(elseBody)); break;
                }
            }
            return new IfNode(conditions, bodies);
        }

        if (now.equals("for")) {
            if (pos < tokens.size() && tokens.get(pos).equals("(")) pos++;
            if (pos < tokens.size() && tokens.get(pos).equals("range")) {
                pos++; pos++; AST countExpr = parseExpression();
                if (pos < tokens.size() && tokens.get(pos).equals(")")) pos++; if (pos < tokens.size() && tokens.get(pos).equals(")")) pos++; if (pos < tokens.size() && tokens.get(pos).equals("{")) pos++; 
                List<AST> bodyStatements = new ArrayList<>();
                while (pos < tokens.size() && !tokens.get(pos).equals("}")) { AST s = parseStatement(); if (s != null) bodyStatements.add(s); }
                if (tokens.get(pos).equals("}")) pos++; return new ForNode(countExpr, new BlockNode(bodyStatements));
            }
        }

        if (TYPES.contains(now)) {
            String varName = tokens.get(pos++); pos++; 
            AST expr = parseExpression();
            if (pos < tokens.size() && tokens.get(pos).equals(";")) pos++;
            return new AssignNode(varName, now, expr, true);
        }

        if (getVariable(now) != null && pos < tokens.size() && tokens.get(pos).equals("[")) {
            pos++; 
            AST indexExpr = parseExpression();
            if (pos < tokens.size() && tokens.get(pos).equals("]")) pos++; 
            if (pos < tokens.size() && tokens.get(pos).equals("=")) pos++; 
            AST valueExpr = parseExpression();
            if (pos < tokens.size() && tokens.get(pos).equals(";")) pos++;
            return new IndexAssignNode(now, indexExpr, valueExpr);
        }

        if (pos < tokens.size() && tokens.get(pos).equals("=")) {
            pos++; AST expr = parseExpression();
            if (pos < tokens.size() && tokens.get(pos).equals(";")) pos++;
            return new AssignNode(now, "", expr, false);
        }

        if (Builtin.isBuiltin(now) || functions.containsKey(now)) {
            List<AST> args = new ArrayList<>();
            if (pos < tokens.size() && tokens.get(pos).equals("(")) {
                pos++; 
                while (pos < tokens.size() && !tokens.get(pos).equals(")")) { args.add(parseExpression()); }
                if (pos < tokens.size() && tokens.get(pos).equals(")")) pos++;
            }
            if (pos < tokens.size() && tokens.get(pos).equals(";")) pos++;
            return new CallNode(now, args);
        }
        return null;
    }

    private static AST parseExpression() {
        String t = tokens.get(pos++); AST left;
        if (t.equals("(")) {
            left = parseExpression(); if (pos < tokens.size() && tokens.get(pos).equals(")")) pos++;
        } else if (t.equals("[") && pos < tokens.size() && tokens.get(pos).equals("]")) {
            pos++; left = new LiteralNode(new ArrayList<Object>());
        } else if (t.equals("lambda")) {
            if (pos < tokens.size() && tokens.get(pos).equals("(")) pos++; 
            String pName = (pos < tokens.size() && !tokens.get(pos).equals(")")) ? tokens.get(pos++) : "";
            if (pos < tokens.size() && tokens.get(pos).equals(")")) pos++; if (pos < tokens.size() && tokens.get(pos).equals("{")) pos++; 
            String lambdaId = "LAMBDA_" + pos; functions.put(lambdaId, pos); functionParams.put(lambdaId, pName);
            skipBlock(); left = new LiteralNode(lambdaId);
        } else if (t.matches("-?\\d+")) {
            left = new LiteralNode(Long.parseLong(t));
        } else if (t.matches("-?\\d+\\.\\d+")) {
            left = new LiteralNode(Double.parseDouble(t));
        } else if (t.startsWith("\"")) {
            left = new LiteralNode(t);
        } else {
            left = new VariableNode(t);
        }

        if (pos < tokens.size()) {
            String op = tokens.get(pos);
            if (op.equals("+") || op.equals("-") || op.equals("*") || op.equals("/") || op.equals("==")) {
                pos++; AST right = parseExpression(); return new BinaryOpNode(op, left, right);
            }
        }
        return left;
    }

    public static void runFunction(String funcName, Object argVal) {
        int savedPos = pos; pos = functions.get(funcName);
        List<AST> funcStatements = new ArrayList<>();
        env = new Environment(env);
        String paramName = functionParams.get(funcName);
        if (!paramName.isEmpty() && argVal != null) { env.put(paramName, createVariable(paramName, String.valueOf(argVal), "string")); }
        while (pos < tokens.size()) {
            if (tokens.get(pos).equals("}")) { pos++; break; }
            AST stmt = parseStatement(); if (stmt != null) funcStatements.add(stmt);
        }
        BlockNode funcBlock = new BlockNode(funcStatements);
        funcBlock.evaluate();
        if (env != null) env = env.getOuter(); pos = savedPos;
    }

    private static void skipBlock() {
        int depth = 1;
        while (depth > 0 && pos < tokens.size()) {
            String t = tokens.get(pos++); if (t.equals("{")) depth++; if (t.equals("}")) depth--;
        }
    }
}
