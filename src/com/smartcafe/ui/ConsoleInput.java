package com.smartcafe.ui;

import java.io.PrintStream;
import java.util.NoSuchElementException;
import java.util.Scanner;

/** 콘솔 입력 검증 도우미. 입력 스트림이 끝나면 EndOfInputException 을 던진다. */
public class ConsoleInput {
    public static class EndOfInputException extends RuntimeException {}

    private final Scanner scanner;
    private final PrintStream out;

    public ConsoleInput(Scanner scanner, PrintStream out) {
        this.scanner = scanner;
        this.out = out;
    }

    public String readLine(String prompt) {
        out.print(prompt);
        out.flush();
        try {
            return scanner.nextLine().trim();
        } catch (NoSuchElementException e) {
            throw new EndOfInputException();
        }
    }

    public int readInt(String prompt, int min, int max) {
        while (true) {
            String line = readLine(prompt);
            try {
                int value = Integer.parseInt(line);
                if (value >= min && value <= max) {
                    return value;
                }
            } catch (NumberFormatException ignored) {
                // fall through to error message
            }
            out.println("  ! " + min + " ~ " + max + " 사이의 숫자를 입력해 주세요.");
        }
    }

    public boolean readYesNo(String prompt) {
        while (true) {
            String line = readLine(prompt + " (y/n): ").toLowerCase();
            if (line.equals("y") || line.equals("yes")) return true;
            if (line.equals("n") || line.equals("no")) return false;
            out.println("  ! y 또는 n 을 입력해 주세요.");
        }
    }
}
