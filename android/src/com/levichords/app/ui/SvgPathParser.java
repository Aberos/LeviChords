package com.levichords.app.ui;

import android.graphics.Path;

final class SvgPathParser {
    private final String data;
    private int position;
    private float currentX;
    private float currentY;
    private float startX;
    private float startY;
    private float lastControlX;
    private float lastControlY;
    private char lastCommand;

    private SvgPathParser(String data) {
        this.data = data;
    }

    static Path parse(String data) {
        return new SvgPathParser(data).build();
    }

    private Path build() {
        Path path = new Path();
        char command = ' ';
        skipSeparators();
        while (position < data.length()) {
            char next = data.charAt(position);
            if (Character.isLetter(next)) {
                command = next;
                position++;
            } else if (command == 'M') {
                command = 'L';
            } else if (command == 'm') {
                command = 'l';
            }
            apply(path, command);
            lastCommand = command;
            skipSeparators();
        }
        return path;
    }

    private void apply(Path path, char command) {
        boolean relative = Character.isLowerCase(command);
        float originX = relative ? currentX : 0;
        float originY = relative ? currentY : 0;
        switch (Character.toUpperCase(command)) {
            case 'M':
                moveTo(path, originX + number(), originY + number());
                break;
            case 'L':
                lineTo(path, originX + number(), originY + number());
                break;
            case 'H':
                lineTo(path, originX + number(), currentY);
                break;
            case 'V':
                lineTo(path, currentX, originY + number());
                break;
            case 'C':
                cubicTo(path, originX + number(), originY + number(), originX + number(), originY + number(),
                        originX + number(), originY + number());
                break;
            case 'S':
                smoothCubicTo(path, originX + number(), originY + number(), originX + number(), originY + number());
                break;
            case 'Z':
                path.close();
                currentX = startX;
                currentY = startY;
                break;
            default:
                throw new IllegalArgumentException("Comando SVG não suportado: " + command);
        }
    }

    private void moveTo(Path path, float x, float y) {
        path.moveTo(x, y);
        currentX = x;
        currentY = y;
        startX = x;
        startY = y;
    }

    private void lineTo(Path path, float x, float y) {
        path.lineTo(x, y);
        currentX = x;
        currentY = y;
    }

    private void cubicTo(Path path, float x1, float y1, float x2, float y2, float x, float y) {
        path.cubicTo(x1, y1, x2, y2, x, y);
        lastControlX = x2;
        lastControlY = y2;
        currentX = x;
        currentY = y;
    }

    private void smoothCubicTo(Path path, float x2, float y2, float x, float y) {
        boolean followsCubic = "CcSs".indexOf(lastCommand) >= 0;
        float x1 = followsCubic ? 2 * currentX - lastControlX : currentX;
        float y1 = followsCubic ? 2 * currentY - lastControlY : currentY;
        cubicTo(path, x1, y1, x2, y2, x, y);
    }

    private float number() {
        skipSeparators();
        int start = position;
        if (position < data.length() && (data.charAt(position) == '-' || data.charAt(position) == '+')) {
            position++;
        }
        boolean seenDot = false;
        while (position < data.length()) {
            char character = data.charAt(position);
            if (Character.isDigit(character)) {
                position++;
            } else if (character == '.' && !seenDot) {
                seenDot = true;
                position++;
            } else {
                break;
            }
        }
        return Float.parseFloat(data.substring(start, position));
    }

    private void skipSeparators() {
        while (position < data.length()) {
            char character = data.charAt(position);
            if (character != ' ' && character != ',') {
                return;
            }
            position++;
        }
    }
}
