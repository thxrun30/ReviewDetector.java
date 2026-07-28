import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ReviewDetector {

    // Set of known spam / suspicious trigger words
    private static final Set<String> SPAM_WORDS = new HashSet<>(Arrays.asList(
        "buy now", "click here", "100% free", "guaranteed", "cheap", "best price",
        "amazing product", "miracle", "risk free", "earn money", "act now", "limited time"
    ));

    // Store processed reviews to track duplicates (normalized review text -> count)
    private static final Map<String, Integer> reviewHistory = new HashMap<>();

    /**
     * Normalizes text by removing punctuation, extra spaces, and converting to lowercase.
     */
    private static String normalizeText(String text) {
        if (text == null) return "";
        return text.toLowerCase().replaceAll("[^a-z0-9\\s]", "").replaceAll("\\s+", " ").trim();
    }

    /**
     * Counts how many spam words/phrases are present in the text.
     */
    public static List<String> findSpamWords(String review) {
        List<String> detectedSpam = new ArrayList<>();
        String lowerReview = review.toLowerCase();

        for (String spamWord : SPAM_WORDS) {
            if (lowerReview.contains(spamWord)) {
                detectedSpam.add(spamWord);
            }
        }
        return detectedSpam;
    }

    /**
     * Checks if the review is a duplicate or near-identical copy of an existing review.
     */
    public static boolean checkAndAddDuplicate(String normalizedReview) {
        if (reviewHistory.containsKey(normalizedReview)) {
            reviewHistory.put(normalizedReview, reviewHistory.get(normalizedReview) + 1);
            return true;
        } else {
            reviewHistory.put(normalizedReview, 1);
            return false;
        }
    }

    /**
     * Calculates authenticity score out of 100%.
     */
    public static double calculateAuthenticityScore(String originalReview, List<String> spamFound, boolean isDuplicate) {
        double score = 100.0;

        // Penalty 1: Duplicate Review (-40 points)
        if (isDuplicate) {
            score -= 40.0;
        }

        // Penalty 2: Spam Words (-15 points per spam word phrase found)
        score -= (spamFound.size() * 15.0);

        // Penalty 3: Excessive ALL CAPS (e.g., "BEST PRODUCT EVER BUY NOW")
        String[] words = originalReview.split("\\s+");
        int capsCount = 0;
        for (String word : words) {
            if (word.length() > 2 && word.equals(word.toUpperCase()) && Character.isLetter(word.charAt(0))) {
                capsCount++;
            }
        }
        if (words.length > 0 && ((double) capsCount / words.length) > 0.3) {
            score -= 15.0; // Excessive caps penalty
        }

        // Penalty 4: Excessive Exclamation Marks ("!!!")
        Pattern exclamationPattern = Pattern.compile("!{2,}");
        Matcher matcher = exclamationPattern.matcher(originalReview);
        if (matcher.find()) {
            score -= 10.0;
        }

        // Ensure score stays within [0.0, 100.0]
        return Math.max(0.0, Math.min(100.0, score));
    }

    /**
     * Analyzes a single review and prints the results.
     */
    public static void analyzeReview(String review) {
        System.out.println("--------------------------------------------------");
        System.out.println("Review: \"" + review + "\"");

        String normalized = normalizeText(review);
        boolean isDuplicate = checkAndAddDuplicate(normalized);
        List<String> spamWordsFound = findSpamWords(review);
        double authenticityScore = calculateAuthenticityScore(review, spamWordsFound, isDuplicate);

        System.out.println("-> Duplicate Detected: " + (isDuplicate ? "YES ⚠️" : "NO "));
        System.out.println("-> Spam Words Found  : " + (spamWordsFound.isEmpty() ? "None" : spamWordsFound));
        System.out.printf("-> Authenticity Score : %.1f%%\n", authenticityScore);

        if (authenticityScore >= 75.0) {
            System.out.println("-> Verdict           : REAL / LEGITIMATE ");
        } else if (authenticityScore >= 45.0) {
            System.out.println("-> Verdict           : SUSPICIOUS ⚠️");
        } else {
            System.out.println("-> Verdict           : FAKE / SPAM ❌");
        }
    }

    public static void main(String[] args) {
        // Test dataset of reviews
        String[] sampleReviews = {
            "I bought this laptop last week. The battery life is decent and performance is smooth.",
            "AMAZING PRODUCT!!! Act now and buy now for best price guaranteed!!!",
            "I bought this laptop last week. The battery life is decent and performance is smooth.", // Duplicate
            "Click here to earn money online with this miracle item!",
            "Great quality, fast shipping, would recommend to a friend."
        };

        System.out.println("=== FAKE PRODUCT REVIEW DETECTOR ===");
        for (String review : sampleReviews) {
            analyzeReview(review);
        }
    }
}