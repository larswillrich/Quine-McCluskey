package com.quinemccluskey;

public class DNFCreatorByQuineMcCluskey {

	private static final String OR = "|";
	private static final String AND = "&";
	private static final String MINUS = "!";
	private static final String BRACKETOPEN = "(";
	private static final String BRACKETCLOSE = ")";

	/**
	 * Intended to compute a DNF with the Quine-McCluskey algorithm.
	 * <p>
	 * <b>Not implemented yet:</b> this method currently always returns
	 * {@code null}. Use {@link JBoolExpressionDNFCreator#run(String)} for a
	 * working DNF conversion.
	 *
	 * @param term expression in the project syntax ({@code +} AND, {@code /} OR, {@code -} NOT)
	 * @return always {@code null} until the algorithm is implemented
	 */
	public static String run(String term) {
		// TODO: implement the Quine-McCluskey algorithm
		return null;
	}
}
