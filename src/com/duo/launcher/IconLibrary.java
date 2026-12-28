package com.duo.launcher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * The launcher's own icon library: generic handhelds, consoles, computers and other game things (assets/library),
 * for players who want a picture for a folder or console that has none, without drawing or finding one. The
 * bundled console icons are offered after them. Names are in the launcher's eleven languages, in I18n's order.
 */
final class IconLibrary {
    private IconLibrary() {}

    /** File name (without .webp) and its name in zh-CN, zh-TW, en, ja, ko, fr, es, de, it, pt, ru. */
    static final String[][] ICONS = {
            {"wide-handheld", "宽屏掌机", "寬螢幕掌機", "Widescreen handheld", "ワイド携帯機", "와이드 휴대용", "Portable grand écran", "Portátil panorámica", "Breitbild-Handheld", "Portatile widescreen", "Portátil widescreen", "Широкоэкранная портативная"},
            {"oled-handheld", "双摇杆掌机", "雙搖桿掌機", "Twin-stick handheld", "ツインスティック携帯機", "듀얼 스틱 휴대용", "Portable à deux sticks", "Portátil de dos sticks", "Handheld mit zwei Sticks", "Portatile a due stick", "Portátil de dois analógicos", "Портативная с двумя стиками"},
            {"cartridge-handheld", "横版卡带掌机", "橫版卡帶掌機", "Cartridge handheld", "横型カートリッジ携帯機", "가로형 카트리지 휴대용", "Portable à cartouches", "Portátil de cartuchos", "Modul-Handheld", "Portatile a cartucce", "Portátil de cartucho", "Картриджная портативная"},
            {"clamshell-small", "小翻盖掌机", "小翻蓋掌機", "Small clamshell", "小型折りたたみ携帯機", "소형 폴더형", "Petite portable à clapet", "Portátil plegable pequeña", "Kleiner Klapp-Handheld", "Piccola a conchiglia", "Portátil dobrável pequena", "Маленькая раскладушка"},
            {"brick-handheld", "竖版掌机", "直版掌機", "Brick handheld", "縦型携帯機", "세로형 휴대용", "Portable brique", "Portátil vertical", "Hochkant-Handheld", "Portatile verticale", "Portátil vertical", "Вертикальная портативная"},
            {"dual-clamshell", "双屏翻盖掌机", "雙螢幕翻蓋掌機", "Dual-screen clamshell", "2画面折りたたみ携帯機", "듀얼 스크린 폴더형", "Portable à clapet double écran", "Plegable de doble pantalla", "Klapp-Handheld mit zwei Bildschirmen", "A conchiglia con due schermi", "Dobrável de duas telas", "Раскладушка с двумя экранами"},
            {"dual-clamshell-3d", "双屏翻盖掌机（大上屏）", "雙螢幕翻蓋掌機（大上螢幕）", "Dual-screen clamshell, wide top", "2画面折りたたみ携帯機（広い上画面）", "듀얼 스크린 폴더형(넓은 위 화면)", "Clapet double écran, haut large", "Plegable doble pantalla, superior ancha", "Klapp-Handheld, breiter oberer Bildschirm", "A conchiglia, schermo superiore largo", "Dobrável de duas telas, superior larga", "Раскладушка, широкий верхний экран"},
            {"hybrid-console", "掌机主机两用", "掌機主機兩用", "Hybrid console", "ハイブリッド機", "하이브리드 콘솔", "Console hybride", "Consola híbrida", "Hybridkonsole", "Console ibrida", "Console híbrido", "Гибридная консоль"},
            {"pc-handheld", "掌上电脑游戏机", "掌上電腦遊戲機", "PC gaming handheld", "PC携帯ゲーム機", "PC 게이밍 휴대용", "PC portable de jeu", "PC portátil para jugar", "PC-Handheld", "PC portatile da gioco", "PC portátil de jogos", "Портативный игровой ПC"},
            {"vertical-retro", "竖版复古掌机", "直版復古掌機", "Vertical retro handheld", "縦型レトロ携帯機", "세로형 레트로 휴대용", "Portable rétro verticale", "Portátil retro vertical", "Hochkant-Retro-Handheld", "Portatile retro verticale", "Portátil retrô vertical", "Вертикальная ретро-портативная"},
            {"clamshell-retro", "翻盖复古掌机", "翻蓋復古掌機", "Clamshell retro handheld", "折りたたみレトロ携帯機", "폴더형 레트로 휴대용", "Portable rétro à clapet", "Portátil retro plegable", "Klapp-Retro-Handheld", "Portatile retro a conchiglia", "Portátil retrô dobrável", "Ретро-раскладушка"},
            {"dual-screen-android", "双屏安卓掌机", "雙螢幕安卓掌機", "Dual-screen Android handheld", "2画面Android携帯機", "듀얼 스크린 안드로이드 휴대용", "Portable Android double écran", "Portátil Android de doble pantalla", "Android-Handheld mit zwei Bildschirmen", "Portatile Android a due schermi", "Portátil Android de duas telas", "Android-портативная с двумя экранами"},
            {"box-8bit", "8 位卡带主机", "8 位元卡帶主機", "8-bit console", "8ビット据え置き機", "8비트 콘솔", "Console 8 bits", "Consola de 8 bits", "8-Bit-Konsole", "Console a 8 bit", "Console de 8 bits", "8-битная консоль"},
            {"console-16bit", "16 位主机（灰）", "16 位元主機（灰）", "16-bit console, grey", "16ビット据え置き機（グレー）", "16비트 콘솔(회색)", "Console 16 bits, grise", "Consola de 16 bits, gris", "16-Bit-Konsole, grau", "Console a 16 bit, grigia", "Console de 16 bits, cinza", "16-битная консоль, серая"},
            {"console-16bit-black", "16 位主机（黑）", "16 位元主機（黑）", "16-bit console, black", "16ビット据え置き機（黒）", "16비트 콘솔(검정)", "Console 16 bits, noire", "Consola de 16 bits, negra", "16-Bit-Konsole, schwarz", "Console a 16 bit, nera", "Console de 16 bits, preto", "16-битная консоль, чёрная"},
            {"console-64bit", "64 位主机", "64 位元主機", "64-bit console", "64ビット据え置き機", "64비트 콘솔", "Console 64 bits", "Consola de 64 bits", "64-Bit-Konsole", "Console a 64 bit", "Console de 64 bits", "64-битная консоль"},
            {"cube-console", "方块主机", "方塊主機", "Cube console", "キューブ型据え置き機", "큐브형 콘솔", "Console cube", "Consola cubo", "Würfelkonsole", "Console a cubo", "Console cubo", "Консоль-куб"},
            {"slim-wand-console", "体感主机", "體感主機", "Motion console", "モーション据え置き機", "모션 콘솔", "Console à détection de mouvement", "Consola de movimiento", "Bewegungskonsole", "Console di movimento", "Console de movimento", "Консоль с датчиком движения"},
            {"disc-console-grey", "光盘主机（灰）", "光碟主機（灰）", "Disc console, grey", "ディスク据え置き機（グレー）", "디스크 콘솔(회색)", "Console à disques, grise", "Consola de discos, gris", "Disc-Konsole, grau", "Console a dischi, grigia", "Console de disco, cinza", "Дисковая консоль, серая"},
            {"round-disc-white", "光盘主机（白）", "光碟主機（白）", "Disc console, white", "ディスク据え置き機（白）", "디스크 콘솔(흰색)", "Console à disques, blanche", "Consola de discos, blanca", "Disc-Konsole, weiß", "Console a dischi, bianca", "Console de disco, branco", "Дисковая консоль, белая"},
            {"tower-console-black", "竖放主机（黑）", "直立主機（黑）", "Tower console, black", "縦置き据え置き機（黒）", "세로형 콘솔(검정)", "Console tour, noire", "Consola vertical, negra", "Tower-Konsole, schwarz", "Console verticale, nera", "Console vertical, preto", "Вертикальная консоль, чёрная"},
            {"modern-white-console", "新款白色主机", "新款白色主機", "Modern console, white", "最新据え置き機（白）", "최신 콘솔(흰색)", "Console moderne, blanche", "Consola moderna, blanca", "Moderne Konsole, weiß", "Console moderna, bianca", "Console moderno, branco", "Современная консоль, белая"},
            {"block-tower-black", "方柱主机（黑）", "方柱主機（黑）", "Block console, black", "ブロック型据え置き機（黒）", "블록형 콘솔(검정)", "Console bloc, noire", "Consola de bloque, negra", "Block-Konsole, schwarz", "Console a blocco, nera", "Console em bloco, preto", "Консоль-блок, чёрная"},
            {"woodgrain-console", "木纹复古主机", "木紋復古主機", "Wood-grain retro console", "木目調レトロ機", "나뭇결 레트로 콘솔", "Console rétro façon bois", "Consola retro de madera", "Retro-Konsole mit Holzdekor", "Console retro effetto legno", "Console retrô amadeirado", "Ретро-консоль под дерево"},
            {"retro-pc", "老式电脑", "老式電腦", "Retro PC", "レトロPC", "레트로 PC", "PC rétro", "PC retro", "Retro-PC", "PC retro", "PC retrô", "Ретро-ПК"},
            {"gaming-laptop", "游戏笔记本", "遊戲筆電", "Gaming laptop", "ゲーミングノートPC", "게이밍 노트북", "PC portable de jeu", "Portátil gaming", "Gaming-Laptop", "Portatile da gioco", "Notebook gamer", "Игровой ноутбук"},
            {"keyboard-computer", "键盘电脑", "鍵盤電腦", "Keyboard computer", "キーボード型パソコン", "키보드형 컴퓨터", "Ordinateur clavier", "Ordenador teclado", "Tastaturcomputer", "Computer a tastiera", "Computador-teclado", "Компьютер-клавиатура"},
            {"allinone-retro", "一体机电脑", "一體機電腦", "All-in-one computer", "一体型パソコン", "일체형 컴퓨터", "Ordinateur tout-en-un", "Ordenador todo en uno", "All-in-One-Computer", "Computer all-in-one", "Computador tudo-em-um", "Моноблок"},
            {"arcade-cabinet", "街机", "街機", "Arcade cabinet", "アーケード筐体", "아케이드 캐비닛", "Borne d’arcade", "Máquina recreativa", "Spielautomat", "Cabinato arcade", "Fliperama", "Игровой автомат"},
            {"arcade-stick", "摇杆", "搖桿", "Arcade stick", "アーケードスティック", "아케이드 스틱", "Stick arcade", "Stick arcade", "Arcade-Stick", "Stick arcade", "Controle arcade", "Аркадный стик"},
            {"light-gun", "光枪", "光槍", "Light gun", "ガンコン", "라이트 건", "Pistolet optique", "Pistola de luz", "Lightgun", "Pistola ottica", "Pistola de luz", "Световой пистолет"},
            {"cartridge", "卡带", "卡帶", "Cartridge", "カートリッジ", "카트리지", "Cartouche", "Cartucho", "Steckmodul", "Cartuccia", "Cartucho", "Картридж"},
            {"game-disc", "游戏光盘", "遊戲光碟", "Game disc", "ゲームディスク", "게임 디스크", "Disque de jeu", "Disco de juego", "Spiel-Disc", "Disco di gioco", "Disco de jogo", "Игровой диск"},
            {"memory-card", "存储卡", "記憶卡", "Memory card", "メモリーカード", "메모리 카드", "Carte mémoire", "Tarjeta de memoria", "Speicherkarte", "Scheda di memoria", "Cartão de memória", "Карта памяти"},
            {"floppy-disk", "软盘", "軟碟", "Floppy disk", "フロッピーディスク", "플로피 디스크", "Disquette", "Disquete", "Diskette", "Floppy disk", "Disquete", "Дискета"},
            {"vr-headset", "VR 头显", "VR 頭戴裝置", "VR headset", "VRヘッドセット", "VR 헤드셋", "Casque VR", "Visor VR", "VR-Brille", "Visore VR", "Óculos VR", "VR-шлем"},
            {"gamepad", "手柄", "手把", "Gamepad", "コントローラー", "게임패드", "Manette", "Mando", "Gamepad", "Controller", "Controle", "Геймпад"},
    };

    /** Name of icon {@code i} in the launcher's language. */
    static String name(int i) {
        int lang = Math.max(0, Math.min(10, I18n.index()));
        return ICONS[i][1 + lang];
    }

    /** A small copy for a menu row (about 90 pixels across). */
    static Bitmap thumb(Context c, String path) {
        BitmapFactory.Options o = new BitmapFactory.Options();
        // shrink to about 90 pixels whatever the picture's size (the icon sets differ)
        o.inJustDecodeBounds = true;
        try (InputStream in = c.getAssets().open(path)) { BitmapFactory.decodeStream(in, null, o); } catch (IOException e) { return null; }
        int big = Math.max(o.outWidth, o.outHeight), n = 1;
        while (big / (n * 2) >= 90) n *= 2;
        o = new BitmapFactory.Options();
        o.inSampleSize = n;
        try (InputStream in = c.getAssets().open(path)) {
            return BitmapFactory.decodeStream(in, null, o);
        } catch (IOException e) {
            return null;
        }
    }

    /**
     * Every picture of one bundled icon set, as "<dir>/<file>": the realistic set (consoles), the earlier cute one
     * (consoles_classic) or the ones before that (consoles_old), tools and genres included.
     */
    static List<String> inFolder(Context c, String dir) {
        List<String> out = new ArrayList<>();
        try {
            String[] all = c.getAssets().list(dir);
            if (all == null) return out;
            java.util.Arrays.sort(all);
            for (String f : all) if (f.endsWith(".png") || f.endsWith(".webp")) out.add(dir + "/" + f);
        } catch (IOException ignored) { }
        return out;
    }

    /** "consoles_old/random-2.webp" -> "RANDOM 2", for a menu row. */
    static String label(String path) {
        String n = path.substring(path.lastIndexOf('/') + 1).replaceAll("\\.(png|webp)$", "");
        return n.replace('-', ' ').toUpperCase(java.util.Locale.ROOT);
    }

    /** The bundled console icons (assets/consoles), as "consoles/<name>.png", tools and genres left out. */
    static List<String> consoles(Context c) {
        List<String> out = new ArrayList<>();
        try {
            String[] all = c.getAssets().list("consoles");
            if (all == null) return out;
            java.util.Arrays.sort(all);
            for (String f : all) {
                if (!f.endsWith(".png") || f.startsWith("genre-")) continue;
                String n = f.substring(0, f.length() - 4);
                if (java.util.Arrays.asList("apps", "custom", "folder", "favorites", "shortcuts", "toolbox", "generic", "desktop", "random", "recent", "search", "settings", "stats", "storage").contains(n)) continue;
                out.add("consoles/" + f);
            }
        } catch (IOException ignored) { }
        return out;
    }
}
