package com.quinemccluskey;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.HashMap;
import java.util.Map;

import org.junit.Test;

public class DNFCreatorByQuineMcCluskeyTest {

	@Test
	public void distributesAndOverOr() {
		assertEquals("A+B/A+C", DNFCreatorByQuineMcCluskey.run("A+(B/C)"));
	}

	@Test
	public void ignoresWhitespace() {
		assertEquals("A+B/A+C", DNFCreatorByQuineMcCluskey.run(" A + ( B / C ) "));
	}

	@Test
	public void combinesToSingleVariable() {
		assertEquals("A", DNFCreatorByQuineMcCluskey.run("A+B/A+-B"));
	}

	@Test
	public void keepsXorAsTwoTerms() {
		assertEquals("-A+B/-B+A", DNFCreatorByQuineMcCluskey.run("A+-B/-A+B"));
	}

	@Test
	public void removesRedundantLiteralsAndTerms() {
		assertEquals("-B+C/A+C", DNFCreatorByQuineMcCluskey.run("(A/-B)+C"));
	}

	@Test
	public void returnsTrueForTautology() {
		assertEquals("true", DNFCreatorByQuineMcCluskey.run("A/-A"));
	}

	@Test
	public void returnsFalseForContradiction() {
		assertEquals("false", DNFCreatorByQuineMcCluskey.run("A+-A"));
	}

	@Test
	public void resultIsEquivalentToInput() {
		assertEquivalent("(A/-B)+C", "A", "B", "C");
		assertEquivalent("-(A+B)+C", "A", "B", "C");
		assertEquivalent("A+(B/C)+-D", "A", "B", "C", "D");
		assertEquivalent("(A/B)+(C/D)", "A", "B", "C", "D");
		assertEquivalent("-(A/B)+(-C+D)", "A", "B", "C", "D");
		assertEquivalent("((A/B)+C)+(-A+-C)", "A", "B", "C");
	}

	@Test
	public void resultIsInDnfForm() {
		String result = DNFCreatorByQuineMcCluskey.run("-(A+B)+(C/D)");
		assertFalse(result.contains("("));
		assertFalse(result.contains(")"));
	}

	@Test
	public void evaluateReadsAssignment() {
		Map<String, Boolean> assignment = new HashMap<>();
		assignment.put("A", false);
		assignment.put("B", false);
		assertFalse(DNFCreatorByQuineMcCluskey.evaluate("A+-B", assignment));
		assignment.put("A", true);
		assertTrue(DNFCreatorByQuineMcCluskey.evaluate("A+-B", assignment));
	}

	@Test(expected = IllegalArgumentException.class)
	public void rejectsDanglingOperator() {
		DNFCreatorByQuineMcCluskey.run("A+");
	}

	@Test(expected = IllegalArgumentException.class)
	public void rejectsJBoolOperators() {
		DNFCreatorByQuineMcCluskey.run("A&B");
	}

	@Test(expected = IllegalArgumentException.class)
	public void rejectsEmptyBrackets() {
		DNFCreatorByQuineMcCluskey.run("()");
	}

	@Test(expected = IllegalArgumentException.class)
	public void rejectsUnbalancedBrackets() {
		DNFCreatorByQuineMcCluskey.run("(A+B");
	}

	@Test(expected = IllegalArgumentException.class)
	public void rejectsTooManyVariables() {
		StringBuilder term = new StringBuilder("V0");
		for (int i = 1; i <= DNFCreatorByQuineMcCluskey.MAX_VARIABLES; i++) {
			term.append("+V").append(i);
		}
		DNFCreatorByQuineMcCluskey.run(term.toString());
	}

	/**
	 * Checks that the minimal DNF and the input give the same truth value for every
	 * assignment of the given variables.
	 */
	private static void assertEquivalent(String term, String... variables) {
		String result = DNFCreatorByQuineMcCluskey.run(term);
		int rows = 1 << variables.length;
		for (int row = 0; row < rows; row++) {
			Map<String, Boolean> assignment = new HashMap<>();
			for (int i = 0; i < variables.length; i++) {
				assignment.put(variables[i], ((row >> (variables.length - 1 - i)) & 1) == 1);
			}
			assertEquals("term " + term + " vs result " + result + " at row " + row,
					DNFCreatorByQuineMcCluskey.evaluate(term, assignment),
					DNFCreatorByQuineMcCluskey.evaluate(result, assignment));
		}
	}
}
