package io.github.gt86love;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JFrame;
import javax.swing.JPanel;

public class Builtin {
    private static JFrame currentFrame = null;
    private static DrawPanel drawPanel = null;

    private static class DrawPanel extends JPanel {
        private final List<Shape> shapes = new ArrayList<>();
        public DrawPanel() {
            setPreferredSize(new Dimension(400, 250));
            setBackground(Color.LIGHT_GRAY);
        }
        public void clearCanvas(Color c) {
            shapes.clear(); setBackground(c); repaint();
        }
        public void addShape(Shape s) {
            shapes.add(s); repaint();
        }
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            for (Shape s : shapes) s.draw(g);
        }
    }

    private interface Shape { void draw(Graphics g); }

    public static boolean isBuiltin(String name) {
        return switch (name) {
            case "puts", "kusa_print", "clear", "input", "Gui.window", "Gui.button",
                 "len", "OpenFile", "WriteFile", "ReadFile", "range", "type", "str", "int", "exit",
                 "Gui.clear", "Gui.rect", "Gui.circle" -> true;
            default -> false;
        };
    }

    public static void execute(String name) {
        switch (name) {
            case "puts"       -> Puts();

            case "kusa_print" -> KusaPrint();
            case "clear"      -> Clear();
            case "input"      -> Input();
            case "len"        -> Len();
            case "OpenFile"   -> OpenFile();
            case "WriteFile"  -> WriteFile();
            case "ReadFile"   -> ReadFile();
            case "range"      -> Range();
            case "type"       -> Type();
            case "str"        -> Str();
            case "int"        -> Int();
            case "exit"       -> System.exit(0);
            default           -> System.out.println("[Error] 未実装関数: " + name);
        }
    }

    private static void Puts() {
        Variable v = App.getVariable("_last_arg");
        if (v != null) {
            System.out.println(v.toString());
        }
    }


    private static void KusaPrint() { System.out.println("ｗｗｗｗｗｗｗｗｗｗｗｗ"); }

    private static void Clear() {
        try {
            if (System.getProperty("os.name").toLowerCase().contains("win")) new ProcessBuilder("cmd", "/c", "cls").inheritIO().start().waitFor();
            else new ProcessBuilder("clear").inheritIO().start().waitFor();
        } catch (Exception e) { System.out.println("\n\n\n"); }
    }

    private static void Input() {
        System.out.print("Input> ");
        String line = new java.util.Scanner(System.in).hasNextLine() ? new java.util.Scanner(System.in).nextLine() : "";
        App.env.put("_input", App.createVariable("_input", line, "string"));
    }

    private static void Len() {
        Variable v = App.getVariable("_last_arg");
        long size = (v != null && v.getValue() instanceof List) ? ((List<?>) v.getValue()).size() : String.valueOf(v != null ? v.getValue() : "").length();
        App.env.put("_return", App.createVariable("_return", String.valueOf(size), "long"));
    }

    private static void OpenFile() {
        Variable v = App.getVariable("_last_arg");
        String f = (v != null) ? v.toString() : "kusa.txt";
        App.env.put("_return", App.createVariable("_return", "FILE_HANDLE::w::" + f, "string"));
    }

    private static void WriteFile() {
        Variable v = App.getVariable("_last_arg");
        String text = (v != null) ? v.toString() : "";
        try { Files.writeString(Paths.get("output.txt"), text, StandardOpenOption.CREATE, StandardOpenOption.APPEND); }
        catch (Exception e) { System.out.println("[Error] 書き込み失敗: " + e.getMessage()); }
    }

    private static void ReadFile() {
        String content = "";
        try { if (Files.exists(Paths.get("output.txt"))) content = Files.readString(Paths.get("output.txt")); }
        catch (Exception e) { System.out.println("[Error] 読み込み失敗: " + e.getMessage()); }
        App.env.put("_return", App.createVariable("_return", content, "string"));
    }

    private static void Range() {
        Variable v = App.getVariable("_last_arg");
        int stop = (v != null) ? Integer.parseInt(v.toString()) : 0;
        List<Object> rangeList = new ArrayList<>();
        for (int i = 0; i < stop; i++) rangeList.add(i);
        App.env.put("_return", App.createVariable("_return", "[]", "list"));
        Variable listVar = App.env.get("_return");
        if (listVar instanceof ListVariable) {
            for (Object item : rangeList) ((ListVariable) listVar).addElement(item);
        }
    }

    private static void Type() {
        Variable v = App.getVariable("_last_arg");
        App.env.put("_return", App.createVariable("_return", v != null ? v.type : "literal", "string"));
    }

    private static void Str() {
        Variable v = App.getVariable("_last_arg");
        App.env.put("_return", App.createVariable("_return", v != null ? v.toString() : "", "string"));
    }

    private static void Int() {
        Variable v = App.getVariable("_last_arg");
        int num = 0;
        try { num = Integer.parseInt(v != null ? v.toString().trim() : "0"); } catch (Exception e) {}
        App.env.put("_return", App.createVariable("_return", String.valueOf(num), "int"));
    }
}
