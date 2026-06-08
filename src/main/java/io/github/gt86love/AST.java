package io.github.gt86love;

import java.util.List;
import java.util.Map;

// 🌟 すべての構文木ノードの頂点に立つ基底クラス
public abstract class AST {
    public abstract Object evaluate();
}

// 1. 生の値（リテラル）を表すノード
class LiteralNode extends AST {
    private final Object value;
    public LiteralNode(Object value) { this.value = value; }
    @Override public Object evaluate() { return this.value; }
}

// 2. 変数の参照を表すノード
class VariableNode extends AST {
    private final String name;
    public VariableNode(String name) { this.name = name; }
    @Override public Object evaluate() {
        Variable v = App.env.get(name);
        if (v == null) {
            System.out.println("\n『" + name + "』って何草ｗｗタイポ草ｗｗｗ定義しろしｗｗｗ🌱\n");
            System.exit(1);
        }
        return v.getValue();
    }
}

// 3. 二項演算を表すノード
class BinaryOpNode extends AST {
    private final String op; private final AST left; private final AST right;
    public BinaryOpNode(String op, AST left, AST right) { this.op = op; this.left = left; this.right = right; }

    @Override
    public Object evaluate() {
        Object l = left.evaluate(); Object r = right.evaluate();
        String s1 = String.valueOf(l).replace("\"", ""); String s2 = String.valueOf(r).replace("\"", "");
        try {
            if (s1.contains(".") || s2.contains(".")) {
                double d1 = Double.parseDouble(s1); double d2 = Double.parseDouble(s2);
                return switch (op) {
                    case "+" -> d1 + d2; case "-" -> d1 - d2; case "*" -> d1 * d2; case "/" -> d1 / d2;
                    case "==" -> d1 == d2; case "!=" -> d1 != d2; default -> 0.0;
                };
            }
            long n1 = Long.parseLong(s1); long n2 = Long.parseLong(s2);
            return switch (op) {
                case "+" -> n1 + n2; case "-" -> n1 - n2; case "*" -> n1 * n2; case "/" -> n1 / n2;
                case "==" -> n1 == n2; case "!=" -> n1 != n2; default -> 0;
            };
        } catch (Exception e) {
            if (op.equals("+")) return "\"" + s1 + s2 + "\"";
            if (op.equals("==")) return s1.equals(s2);
            if (op.equals("!=")) return !s1.equals(s2);
            return "0";
        }
    }
}

// 4. 関数呼び出しを表すノード
class CallNode extends AST {
    private final String name;
    private final List<AST> args;
    public CallNode(String name, List<AST> args) { this.name = name; this.args = args; }

    @Override
    public Object evaluate() {
        if (Builtin.isBuiltin(name)) {
            for (int i = 0; i < args.size(); i++) {
                Object evaluatedArg = args.get(i).evaluate();
                String keyName = (i == 0) ? "_last_arg" : "_last_arg_" + i;
                App.env.put(keyName, App.createVariable(keyName, String.valueOf(evaluatedArg), "string"));
            }
            Builtin.execute(name);
            
            // 🌟【Arrows Tab GUI強制生存ハック】Gui.windowが呼ばれた直後、ウィンドウが表示されきるまでメインスレッドを確実に150msだけ待機させて即死を防ぐ！
            if (name.equals("Gui.window")) {
                try { Thread.sleep(150); } catch (Exception e) {}
            }
            return "0";
        }
        if (App.functions.containsKey(name)) {
            Object argVal = args.isEmpty() ? null : args.get(0).evaluate();
            App.runFunction(name, argVal);
        }
        return "0";
    }
}

// 5. 変数の通常の代入文を表すノード
class AssignNode extends AST {
    private final String varName; private final String type; private final AST expr; private final boolean isDeclaration;
    public AssignNode(String varName, String type, AST expr, boolean isDeclaration) {
        this.varName = varName; this.type = type; this.expr = expr; this.isDeclaration = isDeclaration;
    }
    @Override
    public Object evaluate() {
        Object val = expr.evaluate();
        if (isDeclaration) App.env.put(varName, App.createVariable(varName, String.valueOf(val), type));
        else App.env.update(varName, App.createVariable(varName, String.valueOf(val), App.env.get(varName).type));
        return val;
    }
}

// 6. 🌟【新世界機能：index_assignment】配列・ハッシュの特定の要素を直接書き換える最強ノード！
class IndexAssignNode extends AST {
    private final String varName;
    private final AST indexExpr;
    private final AST valueExpr;

    public IndexAssignNode(String varName, AST indexExpr, AST valueExpr) {
        this.varName = varName;
        this.indexExpr = indexExpr;
        this.valueExpr = valueExpr;
    }

    @SuppressWarnings("unchecked")
    @Override
    public Object evaluate() {
        Variable v = App.env.get(varName);
        if (v == null) {
            System.out.println("\n『" + varName + "』は未定義草ｗｗ代入不可避ｗｗ🌱\n");
            System.exit(1);
        }
        Object idx = indexExpr.evaluate();
        Object val = valueExpr.evaluate();
        
        String cleanIdx = String.valueOf(idx).replace("\"", "").trim();
        String cleanVal = String.valueOf(val).replace("\"", "");

        // ポリモーフィズム：ListVariableかHashVariableかで安全にJavaのコレクションを上書き書き換え！
        if (v instanceof ListVariable) {
            int i = Integer.parseInt(cleanIdx);
            List<Object> list = (List<Object>) v.getValue();
            if (i >= 0 && i < list.size()) {
                list.set(i, cleanVal);
            }
        } else if (v instanceof HashVariable) {
            Map<Object, Object> map = (Map<Object, Object>) v.getValue();
            map.put(cleanIdx, cleanVal);
        }
        return val;
    }
}

// 7. if-elif-else 連鎖ノード
class IfNode extends AST {
    private final List<AST> conditions; private final List<AST> bodies;
    public IfNode(List<AST> conditions, List<AST> bodies) { this.conditions = conditions; this.bodies = bodies; }
    @Override
    public Object evaluate() {
        for (int i = 0; i < conditions.size(); i++) {
            Object condVal = conditions.get(i).evaluate();
            if (Boolean.TRUE.equals(condVal) || "true".equals(String.valueOf(condVal))) {
                App.env = new Environment(App.env); Object res = bodies.get(i).evaluate();
                if (App.env != null) App.env = App.env.getOuter(); return res;
            }
        }
        return "0";
    }
}

// 8. 拡張forループノード
class ForNode extends AST {
    private final AST countExpr; private final AST bodyBlock;
    public ForNode(AST countExpr, AST bodyBlock) { this.countExpr = countExpr; this.bodyBlock = bodyBlock; }
    @Override
    public Object evaluate() {
        Object target = countExpr.evaluate(); int limit = 0;
        try { limit = Integer.parseInt(String.valueOf(target)); } catch (Exception e) { limit = 3; }
        Object lastRes = "0";
        for (int i = 0; i < limit; i++) {
            App.env.put("_item", App.createVariable("_item", String.valueOf(i), "int"));
            lastRes = bodyBlock.evaluate();
        }
        return lastRes;
    }
}

// 9. ブロック実行ノード
class BlockNode extends AST {
    private final List<AST> statements;
    public BlockNode(List<AST> statements) { this.statements = statements; }
    @Override
    public Object evaluate() {
        Object lastRes = "0";
        for (AST stmt : statements) { lastRes = stmt.evaluate(); }
        return lastRes;
    }
}
