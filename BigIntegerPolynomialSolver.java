import java.io.*;
import java.math.BigInteger;
import java.nio.file.*;
import java.util.*;

public class BigIntegerPolynomialSolver {

    public static void main(String[] args) throws Exception {
        String content = Files.readString(Path.of("input2.json"));
        Map<String, Object> parsed = parseSimpleJson(content);

        @SuppressWarnings("unchecked")
        Map<String, Object> keys = (Map<String, Object>) parsed.get("keys");
        int n = Integer.parseInt(keys.get("n").toString());
        int k = Integer.parseInt(keys.get("k").toString());

        List<Point> points = new ArrayList<>();
        for (String key : parsed.keySet()) {
            if (key.equals("keys"))
                continue;
            @SuppressWarnings("unchecked")
            Map<String, Object> node = (Map<String, Object>) parsed.get(key);
            int x = Integer.parseInt(key);
            int base = Integer.parseInt(node.get("base").toString());
            String valueStr = node.get("value").toString();
            BigInteger y = new BigInteger(valueStr, base);
            points.add(new Point(BigInteger.valueOf(x), y));
        }

        if (points.size() < k) {
            System.out.println("Insufficient points to solve.");
            return;
        }
        points.sort(Comparator.comparing(p -> p.x));

        BigInteger[][] V = new BigInteger[k][k];
        BigInteger[] Y = new BigInteger[k];
        for (int i = 0; i < k; i++) {
            BigInteger x = points.get(i).x;
            Y[i] = points.get(i).y;
            BigInteger pow = BigInteger.ONE;
            for (int j = 0; j < k; j++) {
                V[i][j] = pow;
                pow = pow.multiply(x);
            }
        }

        BigInteger[] coefficients = solveLinearSystem(V, Y);
        if (coefficients == null) {
            System.out.println("Cannot solve polynomial system.");
            return;
        }

        System.out.println("Secret constant c = " + coefficients[0]);
    }

    static Map<String, Object> parseSimpleJson(String s) {
        s = removeWhitespaceOutsideStrings(s);
        return parseObject(new StringReader(s));
    }

    static String removeWhitespaceOutsideStrings(String s) {
        StringBuilder out = new StringBuilder();
        boolean inString = false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '"' && (i == 0 || s.charAt(i - 1) != '\\')) {
                inString = !inString;
                out.append(c);
            } else if (!inString && Character.isWhitespace(c)) {
                // skip
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }

    static Map<String, Object> parseObject(StringReader r) {
        Map<String, Object> map = new LinkedHashMap<>();
        expectChar(r, '{');
        while (true) {
            if (peek(r) == '}') {
                readChar(r); // consume
                break;
            }
            String key = parseString(r);
            expectChar(r, ':');
            Object val;
            char p = peek(r);
            if (p == '{') {
                val = parseObject(r);
            } else if (p == '"') {
                val = parseString(r);
            } else if ((p >= '0' && p <= '9') || p == '-' || p == '+') {
                val = parseNumber(r);
            } else {
                val = parseLiteral(r);
            }
            map.put(key, val);
            if (peek(r) == ',') {
                readChar(r);
                continue;
            } else if (peek(r) == '}') {
                continue;
            } else {
            }
        }
        return map;
    }

    static String parseString(StringReader r) {
        expectChar(r, '"');
        StringBuilder sb = new StringBuilder();
        while (true) {
            char c = readChar(r);
            if (c == '"')
                break;
            if (c == '\\') {
                char next = readChar(r);
                sb.append(next);
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    static String parseNumber(StringReader r) {
        StringBuilder sb = new StringBuilder();
        while (true) {
            int ci = peekInt(r);
            if (ci == -1)
                break;
            char c = (char) ci;
            if ((c >= '0' && c <= '9') || c == '-' || c == '+') {
                sb.append(c);
                readChar(r);
            } else {
                break;
            }
        }
        return sb.toString();
    }

    static Object parseLiteral(StringReader r) {
        StringBuilder sb = new StringBuilder();
        while (true) {
            int ci = peekInt(r);
            if (ci == -1)
                break;
            char c = (char) ci;
            if (Character.isLetter(c)) {
                sb.append(c);
                readChar(r);
            } else
                break;
        }
        return sb.toString();
    }

    static char peek(StringReader r) {
        try {
            r.mark(1);
            int i = r.read();
            r.reset();
            if (i == -1)
                return (char) -1;
            return (char) i;
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    static int peekInt(StringReader r) {
        try {
            r.mark(1);
            int i = r.read();
            r.reset();
            return i;
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    static char readChar(StringReader r) {
        try {
            int i = r.read();
            if (i == -1)
                return (char) -1;
            return (char) i;
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    static void expectChar(StringReader r, char want) {
        char c = readChar(r);
        if (c != want)
            throw new RuntimeException("Expected '" + want + "' but got '" + c + "'");
    }

    static class Point {
        BigInteger x, y;

        Point(BigInteger x, BigInteger y) {
            this.x = x;
            this.y = y;
        }
    }

    static BigInteger[] solveLinearSystem(BigInteger[][] A, BigInteger[] b) {
        int n = b.length;

        BigInteger[][] M = new BigInteger[n][n + 1];
        for (int i = 0; i < n; i++) {
            System.arraycopy(A[i], 0, M[i], 0, n);
            M[i][n] = b[i];
        }

        for (int i = 0; i < n; i++) {
            int maxRow = i;
            for (int r = i + 1; r < n; r++) {
                if (M[r][i].abs().compareTo(M[maxRow][i].abs()) > 0)
                    maxRow = r;
            }
            BigInteger[] tempRow = M[i];
            M[i] = M[maxRow];
            M[maxRow] = tempRow;

            if (M[i][i].equals(BigInteger.ZERO))
                return null;

            BigInteger pivot = M[i][i];
            for (int c = i; c <= n; c++)
                M[i][c] = M[i][c].divide(pivot);

            for (int r = i + 1; r < n; r++) {
                BigInteger factor = M[r][i];
                for (int c = i; c <= n; c++) {
                    M[r][c] = M[r][c].subtract(factor.multiply(M[i][c]));
                }
            }
        }

        BigInteger[] x = new BigInteger[n];
        for (int i = n - 1; i >= 0; i--) {
            BigInteger sum = M[i][n];
            for (int j = i + 1; j < n; j++) {
                sum = sum.subtract(M[i][j].multiply(x[j]));
            }
            x[i] = sum;
        }
        return x;
    }
}