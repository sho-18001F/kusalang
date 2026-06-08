package io.github.gt86love;

import java.util.HashMap;
import java.util.Map;

public class Environment {
    // 🌟 外部スコープ（親環境）への安全な参照
    private final Environment outer;
    // 🌟 HashMapで変数の名前と中身（値を保持するオブジェクト）を完璧に一括管理！
    private final Map<String, Variable> values = new HashMap<>();

    // コンストラクタ：親のスコープを引数として受け取ってチェーンを繋ぐ草ｗ
    public Environment(Environment outer) {
        this.outer = outer;
    }

    // 変数を新しく定義・登録する
    public void put(String name, Variable var) {
        values.put(name, var);
    }

    // スコープチェーンを再帰的に遡って、変数が存在するか確認する
    public boolean contains(String name) {
        if (values.containsKey(name)) return true;
        if (outer != null) return outer.contains(name);
        return false;
    }

    // スコープチェーンを再帰的に遡って、変数の中身（値）を引き抜く
    public Variable get(String name) {
        if (values.containsKey(name)) return values.get(name);
        if (outer != null) return outer.get(name);
        return null;
    }

    // 既存の変数の値を書き換える（再代入「=」の処理用）
    public void update(String name, Variable var) {
        if (values.containsKey(name)) {
            values.put(name, var);
        } else if (outer != null && outer.contains(name)) {
            outer.update(name, var); // 親のスコープ側にある変数を再帰的に書き換える！
        } else {
            values.put(name, var); // どこにもなければ現在のローカルに新規登録
        }
    }

    // 🌟【超重要】App.java側が関数やブロックを抜ける時に、親の環境へ引き戻すための安全なゲッター
    public Environment getOuter() {
        return this.outer;
    }

    // 現在の環境の全変数を取得する（デバッグ・リフレクション回避用）
    public Map<String, Variable> getValues() {
        return values;
    }
}
