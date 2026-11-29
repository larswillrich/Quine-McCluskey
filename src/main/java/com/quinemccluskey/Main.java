package com.quinemccluskey;

/**
 * Command line entry point. Prints the DNF, the simplified form, the factorised
 * form and the minimal DNF of one expression in the project syntax.
 * <p>
 * Example: {@code ./gradlew run --args='A+(B/C)'}
 */
public class Main {

	private static final String USAGE = "Usage: Main \"<expression>\"\n"
			+ "  + AND, / OR, - NOT, ( ) brackets, e.g. \"(A/-B)+C\"";

	public static void main(String[] args) {
		if (args.length == 1 && ("-h".equals(args[0]) || "--help".equals(args[0]))) {
			System.out.println(USAGE);
			return;
		}
		if (args.length != 1) {
			System.err.println(USAGE);
			System.exit(2);
			return;
		}

		String term = args[0].replaceAll("\\s+", "");
		try {
			System.out.println("DNF:        " + JBoolExpressionDNFCreator.run(term));
			System.out.println("Simplified: " + JBoolExpressionDNFCreator.simplify(term));
			System.out.println("Factorised: " + Factoriser.find(term, 0));
			System.out.println("Minimal:    " + DNFCreatorByQuineMcCluskey.run(term));
		} catch (RuntimeException e) {
			System.err.println("error: " + e.getMessage());
			System.exit(1);
		}
	}
}
