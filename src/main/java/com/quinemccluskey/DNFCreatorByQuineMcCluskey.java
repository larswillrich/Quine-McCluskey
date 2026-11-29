package com.quinemccluskey;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import com.google.common.base.Joiner;

/**
 * Computes a minimal disjunctive normal form (sum of products) with the
 * Quine-McCluskey method.
 * <p>
 * The expression is evaluated for every assignment of its variables (truth
 * table), the prime implicants are found by repeatedly combining terms that
 * differ in exactly one variable, and a cover of the true rows is selected
 * (essential prime implicants first, then greedily). The cover is minimal in
 * the usual textbook cases, but the greedy step does not guarantee a global
 * minimum for every input.
 * <p>
 * Syntax of the input (whitespace is ignored): {@code +} AND, {@code /} OR,
 * {@code -} NOT (unary, binds to the following variable or bracket group),
 * brackets {@code ( )}. AND binds tighter than OR. Variables are identifiers of
 * letters, digits and underscores; the identifiers {@code true} and
 * {@code false} are constants, so the output of {@link #run(String)} can be
 * passed to {@link #evaluate(String, Map)} again.
 * <p>
 * Output syntax: terms are joined with {@code /}, literals with {@code +}, and
 * negated literals start with {@code -}. Constant results are {@code true} and
 * {@code false}. Terms and literals are sorted, so the output is deterministic.
 */
public class DNFCreatorByQuineMcCluskey {

	/** Upper bound for the number of variables, because the truth table has 2^n rows. */
	public static final int MAX_VARIABLES = 16;

	private static final String TRUE_VALUE = "true";
	private static final String FALSE_VALUE = "false";
	private static final String AND = "+";
	private static final String OR = "/";
	private static final String NOT = "-";

	/**
	 * Returns a minimal DNF of the given expression in the project syntax.
	 *
	 * @param term expression in the project syntax ({@code +} AND, {@code /} OR, {@code -} NOT)
	 * @return the minimal DNF, or {@code true} / {@code false} for constant results
	 * @throws IllegalArgumentException if the expression is malformed or has more than {@link #MAX_VARIABLES} variables
	 */
	public static String run(String term) {
		Node root = parse(term);

		Set<String> variableSet = new TreeSet<>();
		root.collectVariables(variableSet);
		List<String> variables = new ArrayList<>(variableSet);
		int n = variables.size();
		if (n > MAX_VARIABLES) {
			throw new IllegalArgumentException("too many variables: " + n + " (maximum is " + MAX_VARIABLES + ")");
		}

		Set<Integer> minterms = new TreeSet<>();
		int rows = 1 << n;
		for (int row = 0; row < rows; row++) {
			if (root.evaluate(assignmentForRow(variables, row))) {
				minterms.add(row);
			}
		}

		if (minterms.isEmpty()) {
			return FALSE_VALUE;
		}
		if (minterms.size() == rows) {
			return TRUE_VALUE;
		}

		List<Implicant> primes = primeImplicants(minterms);
		List<Implicant> cover = minimalCover(minterms, primes);
		return toSumOfProducts(cover, variables);
	}

	/**
	 * Evaluates an expression in the project syntax for one assignment.
	 *
	 * @param term       expression in the project syntax
	 * @param assignment truth value for every variable of the expression
	 * @return the truth value of the expression
	 * @throws IllegalArgumentException if the expression is malformed or a variable has no value
	 */
	public static boolean evaluate(String term, Map<String, Boolean> assignment) {
		return parse(term).evaluate(assignment);
	}

	private static Map<String, Boolean> assignmentForRow(List<String> variables, int row) {
		Map<String, Boolean> assignment = new HashMap<>();
		int n = variables.size();
		for (int i = 0; i < n; i++) {
			assignment.put(variables.get(i), ((row >> (n - 1 - i)) & 1) == 1);
		}
		return assignment;
	}

	/**
	 * Combines minterms (and combined implicants) that differ in one bit until no
	 * further combination is possible. Implicants that were never combined are the
	 * prime implicants.
	 */
	private static List<Implicant> primeImplicants(Set<Integer> minterms) {
		Set<Implicant> current = new HashSet<>();
		for (int minterm : minterms) {
			current.add(new Implicant(minterm, 0));
		}

		List<Implicant> primes = new ArrayList<>();
		while (!current.isEmpty()) {
			// Bucket key: mask * 32 + number of one bits in the value. Only buckets with the
			// same mask and a one-bit difference in the count can combine.
			Map<Integer, List<Implicant>> buckets = new HashMap<>();
			for (Implicant implicant : current) {
				int key = implicant.mask * 32 + Integer.bitCount(implicant.value);
				List<Implicant> bucket = buckets.get(key);
				if (bucket == null) {
					bucket = new ArrayList<>();
					buckets.put(key, bucket);
				}
				bucket.add(implicant);
			}

			Set<Implicant> combined = new HashSet<>();
			Set<Implicant> next = new HashSet<>();
			for (Map.Entry<Integer, List<Implicant>> entry : buckets.entrySet()) {
				List<Implicant> upper = buckets.get(entry.getKey() + 1);
				if (upper == null) {
					continue;
				}
				for (Implicant a : entry.getValue()) {
					for (Implicant b : upper) {
						int diff = a.value ^ b.value;
						if (Integer.bitCount(diff) == 1) {
							next.add(new Implicant(a.value, a.mask | diff));
							combined.add(a);
							combined.add(b);
						}
					}
				}
			}

			for (Implicant implicant : current) {
				if (!combined.contains(implicant)) {
					primes.add(implicant);
				}
			}
			current = next;
		}
		return primes;
	}

	/**
	 * Selects a cover of all minterms: first the essential prime implicants (the only
	 * prime covering some minterm), then repeatedly the prime covering the most
	 * remaining minterms, preferring fewer literals on ties.
	 */
	private static List<Implicant> minimalCover(Set<Integer> minterms, List<Implicant> primes) {
		List<Implicant> sorted = new ArrayList<>(primes);
		Collections.sort(sorted, Implicant.ORDER);

		Set<Integer> uncovered = new TreeSet<>(minterms);
		List<Implicant> chosen = new ArrayList<>();

		for (int minterm : minterms) {
			if (!uncovered.contains(minterm)) {
				continue;
			}
			Implicant onlyCover = null;
			int coverCount = 0;
			for (Implicant prime : sorted) {
				if (prime.covers(minterm)) {
					onlyCover = prime;
					coverCount++;
				}
			}
			if (coverCount == 1) {
				choose(onlyCover, chosen, uncovered);
			}
		}

		while (!uncovered.isEmpty()) {
			Implicant best = null;
			int bestCount = 0;
			for (Implicant prime : sorted) {
				if (chosen.contains(prime)) {
					continue;
				}
				int count = 0;
				for (int minterm : uncovered) {
					if (prime.covers(minterm)) {
						count++;
					}
				}
				if (count > bestCount) {
					best = prime;
					bestCount = count;
				}
			}
			choose(best, chosen, uncovered);
		}
		return chosen;
	}

	private static void choose(Implicant prime, List<Implicant> chosen, Set<Integer> uncovered) {
		chosen.add(prime);
		Iterator<Integer> iterator = uncovered.iterator();
		while (iterator.hasNext()) {
			if (prime.covers(iterator.next())) {
				iterator.remove();
			}
		}
	}

	private static String toSumOfProducts(List<Implicant> cover, List<String> variables) {
		int n = variables.size();
		List<String> products = new ArrayList<>();
		for (Implicant implicant : cover) {
			StringBuilder product = new StringBuilder();
			List<String> literals = new ArrayList<>();
			for (int i = 0; i < n; i++) {
				int bit = n - 1 - i;
				if (((implicant.mask >> bit) & 1) == 1) {
					continue;
				}
				boolean positive = ((implicant.value >> bit) & 1) == 1;
				literals.add((positive ? "" : NOT) + variables.get(i));
			}
			Collections.sort(literals);
			product.append(Joiner.on(AND).join(literals));
			products.add(product.toString());
		}
		Collections.sort(products);
		return Joiner.on(OR).join(products);
	}

	private static Node parse(String term) {
		return new Parser(term).parseExpression();
	}

	/** A cube of the truth table: bits set in {@code mask} are don't-cares. */
	private static final class Implicant {

		static final Comparator<Implicant> ORDER = Comparator
				.comparingInt((Implicant p) -> -Integer.bitCount(p.mask))
				.thenComparingInt(p -> p.value)
				.thenComparingInt(p -> p.mask);

		final int value;
		final int mask;

		Implicant(int value, int mask) {
			this.mask = mask;
			this.value = value & ~mask;
		}

		boolean covers(int minterm) {
			return (minterm & ~mask) == value;
		}

		@Override
		public boolean equals(Object other) {
			if (!(other instanceof Implicant)) {
				return false;
			}
			Implicant that = (Implicant) other;
			return value == that.value && mask == that.mask;
		}

		@Override
		public int hashCode() {
			return 31 * value + mask;
		}
	}

	private enum Kind {
		VARIABLE, CONSTANT, NOT, AND, OR
	}

	/** Syntax tree of a parsed expression. */
	private static final class Node {

		final Kind kind;
		final String name;
		final List<Node> children;

		Node(Kind kind, String name, List<Node> children) {
			this.kind = kind;
			this.name = name;
			this.children = children;
		}

		void collectVariables(Set<String> out) {
			if (kind == Kind.VARIABLE) {
				out.add(name);
			}
			for (Node child : children) {
				child.collectVariables(out);
			}
		}

		boolean evaluate(Map<String, Boolean> assignment) {
			switch (kind) {
			case CONSTANT:
				return Boolean.parseBoolean(name);
			case VARIABLE:
				Boolean value = assignment.get(name);
				if (value == null) {
					throw new IllegalArgumentException("no value given for variable " + name);
				}
				return value;
			case NOT:
				return !children.get(0).evaluate(assignment);
			case AND:
				for (Node child : children) {
					if (!child.evaluate(assignment)) {
						return false;
					}
				}
				return true;
			case OR:
				for (Node child : children) {
					if (child.evaluate(assignment)) {
						return true;
					}
				}
				return false;
			default:
				throw new IllegalStateException("unknown node kind " + kind);
			}
		}
	}

	/** Recursive-descent parser: OR is lowest precedence, then AND, then unary NOT. */
	private static final class Parser {

		private final String input;
		private int pos;

		Parser(String term) {
			this.input = term.replaceAll("\\s+", "");
		}

		Node parseExpression() {
			Node node = parseOr();
			if (pos != input.length()) {
				throw error("unexpected '" + input.charAt(pos) + "'");
			}
			return node;
		}

		private Node parseOr() {
			List<Node> operands = new ArrayList<>();
			operands.add(parseAnd());
			while (peek(OR.charAt(0))) {
				pos++;
				operands.add(parseAnd());
			}
			return operands.size() == 1 ? operands.get(0) : new Node(Kind.OR, null, operands);
		}

		private Node parseAnd() {
			List<Node> operands = new ArrayList<>();
			operands.add(parseUnary());
			while (peek(AND.charAt(0))) {
				pos++;
				operands.add(parseUnary());
			}
			return operands.size() == 1 ? operands.get(0) : new Node(Kind.AND, null, operands);
		}

		private Node parseUnary() {
			if (peek(NOT.charAt(0))) {
				pos++;
				return new Node(Kind.NOT, null, Collections.singletonList(parseUnary()));
			}
			return parseAtom();
		}

		private Node parseAtom() {
			if (pos >= input.length()) {
				throw error("unexpected end of expression");
			}
			if (peek('(')) {
				pos++;
				Node inner = parseOr();
				if (!peek(')')) {
					throw error("missing ')'");
				}
				pos++;
				return inner;
			}
			int start = pos;
			while (pos < input.length() && isVariableChar(input.charAt(pos))) {
				pos++;
			}
			if (start == pos) {
				throw error("expected a variable, '-' or '('");
			}
			String name = input.substring(start, pos);
			Kind kind = TRUE_VALUE.equals(name) || FALSE_VALUE.equals(name) ? Kind.CONSTANT : Kind.VARIABLE;
			return new Node(kind, name, Collections.<Node>emptyList());
		}

		private boolean peek(char expected) {
			return pos < input.length() && input.charAt(pos) == expected;
		}

		private static boolean isVariableChar(char c) {
			return Character.isLetterOrDigit(c) || c == '_';
		}

		private IllegalArgumentException error(String message) {
			return new IllegalArgumentException(message + " at position " + pos + " in \"" + input + "\"");
		}
	}
}
