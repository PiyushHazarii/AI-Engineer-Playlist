// Coding agent ki practice file. Isme bug daalo, phir `uv run main.py` chalao.
// main() har result ke saath expected answer bhi print karta hai,
// taaki output dekh ke turant pata chale kya toota hai.

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class Practice {
    // Returns the sum of all elements in a List of Longs.
    public static long sum_array(List<Long> a) {
        // {2,3,3} 8
        long total = 0L;
        for (long val : a) {
            total += val;
        }
        // 0 int
        return total;
    }

    public static int add(int a, int b) { // Returns the sum of two integers
        return a + b;
    }

    public static int factorial(int n) { // Returns the factorial of n
        int result = 1;
        for (int i = 2; i <= n; i++) {
            result = result * i;
        }
        return result;
    }

    public static boolean isPrime(int n) { // Checks if a number is prime
        if (n < 2) {
            return false;
        }
        for (int i = 2; (long) i * i <= n; i++) {
            if (n % i == 0) {
                return false;
            }
        }
        return true;
    }

    public static int findMax(List<Integer> nums) { // Returns the maximum integer in a list
        int best = nums.get(0);
        for (int i = 1; i < nums.size(); i++) {
            if (nums.get(i) > best) {
                best = nums.get(i);
            }
        }
        return best;
    }

    public static double average(List<Integer> nums) { // Returns the average of a list of integers
        int sum = 0;
        for (int x : nums) {
            sum += x;
        }
        return (double) sum / nums.size();
    }

    public static String reverseString(String s) { // Returns the reversed version of the input string
        String reversed = "";
        for (int i = s.length() - 1; i >= 0; i--) {
            reversed += s.charAt(i);
        }
        return reversed;
    }

    public static int countVowels(String s) {
        int count = 0;
        for (char c : s.toCharArray()) {
            c = Character.toLowerCase(c);
            if (c == 'a' || c == 'e' || c == 'i' || c == 'o' || c == 'u') {
                count++;
            }
        }
        return count;
    }

    public static void main(String[] args) {
        List<Integer> marks = Arrays.asList(72, 95, 60, 88, 45);
        List<Long> a = Arrays.asList(1L, 2L, 3L);
        System.out.println("sum_array result is " + sum_array(a));

        System.out.println("add(2, 3)              = " + add(2, 3) + "     (expected 5)");
        System.out.println("factorial(5)           = " + factorial(5) + "   (expected 120)");
        System.out.println("isPrime(7)             = " + (isPrime(-7) ? 1 : 0) + "     (expected 1)");
        System.out.println("isPrime(10)            = " + (isPrime(10) ? 1 : 0) + "     (expected 0)");
        System.out.println("findMax(marks)         = " + findMax(marks) + "    (expected 95)");
        System.out.println("average(marks)         = " + average(marks) + "    (expected 72)");
        System.out.println("reverseString(hello)   = " + reverseString("hello") + " (expected olleh)");
        System.out.println("countVowels(Education) = " + countVowels("Education") + "     (expected 5)");
    }
}
