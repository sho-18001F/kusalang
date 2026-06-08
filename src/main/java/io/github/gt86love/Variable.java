package io.github.gt86love;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// 🌟【おチビちゃん再設計】共通フィールドと引数名を ident, text, type に完全統一した親クラス！
public abstract class Variable {
    public String ident;
    public String text;
    public String type;

    // 🌟 すべての派生クラスが共通して呼び出す、世界一スッキリしたコンストラクタ！
    public Variable(String ident, String text, String type) {
        this.ident = ident;
        this.text = text;
        this.type = type;
    }

    public abstract Object getValue();
    @Override
    public abstract String toString();
}

// ==========================================
// 🌟 変数名（識別子）を Variable 一族として定義するクラス
// ==========================================
class IdentVariable extends Variable {
    public IdentVariable(String ident, String text) {
        super(ident, text, "ident");
    }
    @Override public Object getValue() { return this.text; }
    @Override public String toString() { return this.text; }
}

// ==========================================
// 🌟 整数・浮動小数点（数値）系の派生クラス群
// ==========================================

class ShortVariable extends Variable {
    private final short value;
    public ShortVariable(String ident, String text) { 
        super(ident, text, "short"); 
        this.value = Short.parseShort(text); 
    }
    @Override public Object getValue() { return this.value; }
    @Override public String toString() { return String.valueOf(this.value); }
}

class UShortVariable extends Variable {
    private final int value;
    public UShortVariable(String ident, String text) { 
        super(ident, text, "ushort"); 
        this.value = Integer.parseInt(text) & 0xFFFF; 
    }
    @Override public Object getValue() { return this.value; }
    @Override public String toString() { return String.valueOf(this.value); }
}

class IntVariable extends Variable {
    private final int value;
    public IntVariable(String ident, String text) { 
        super(ident, text, "int"); 
        this.value = Integer.parseInt(text); 
    }
    @Override public Object getValue() { return this.value; }
    @Override public String toString() { return String.valueOf(this.value); }
}

class UIntVariable extends Variable {
    private final long value;
    public UIntVariable(String ident, String text) { 
        super(ident, text, "uint"); 
        this.value = Long.parseLong(text) & 0xFFFFFFFFL; 
    }
    @Override public Object getValue() { return this.value; }
    @Override public String toString() { return String.valueOf(this.value); }
}

class LongVariable extends Variable {
    private final long value;
    public LongVariable(String ident, String text, String type) { 
        super(ident, text, type); 
        this.value = Long.parseLong(text); 
    }
    @Override public Object getValue() { return this.value; }
    @Override public String toString() { return String.valueOf(this.value); }
}

class ULongVariable extends Variable {
    private final BigInteger value;
    public ULongVariable(String ident, String text, String type) { 
        super(ident, text, type); 
        this.value = new BigInteger(text); 
    }
    @Override public Object getValue() { return this.value; }
    @Override public String toString() { return this.value.toString(); }
}

class DoubleVariable extends Variable {
    private final double value;
    public DoubleVariable(String ident, String text) { 
        super(ident, text, "double"); 
        this.value = Double.parseDouble(text); 
    }
    @Override public Object getValue() { return this.value; }
    @Override public String toString() { return String.valueOf(this.value); }
}

// ==========================================
// 🌟 その他の基本・コンテナ派生クラス群
// ==========================================

class StringVariable extends Variable {
    private final String value;
    public StringVariable(String ident, String text) { 
        super(ident, text, "string"); 
        this.value = text; 
    }
    @Override public Object getValue() { return this.value; }
    @Override public String toString() { return this.value.replace("\"", ""); }
}

class BooleanVariable extends Variable {
    private final boolean value;
    public BooleanVariable(String ident, String text) { 
        super(ident, text, "boolean"); 
        this.value = Boolean.parseBoolean(text); 
    }
    @Override public Object getValue() { return this.value; }
    @Override public String toString() { return String.valueOf(this.value); }
}

class ListVariable extends Variable {
    private final List<Object> value;
    public ListVariable(String ident, String text) { super(ident, text, "list"); this.value = new ArrayList<>(); }
    public ListVariable(String ident, String text, List<Object> value) { super(ident, text, "list"); this.value = value; }
    public void addElement(Object item) { this.value.add(item); }
    @Override public Object getValue() { return this.value; }
    @Override public String toString() { return this.value.toString(); }
}

class HashVariable extends Variable {
    private final Map<Object, Object> value;
    public HashVariable(String ident, String text) { super(ident, text, "hash"); this.value = new HashMap<>(); }
    public void putElement(Object key, Object val) { this.value.put(key, val); }
    @Override public Object getValue() { return this.value; }
    @Override public String toString() { return this.value.toString(); }
}
