package com.commerce.enrich;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import edu.stanford.nlp.ling.CoreLabel;
import edu.stanford.nlp.ling.IndexedWord;
import edu.stanford.nlp.pipeline.CoreDocument;
import edu.stanford.nlp.pipeline.CoreSentence;
import edu.stanford.nlp.pipeline.StanfordCoreNLP;
import edu.stanford.nlp.semgraph.SemanticGraph;
import edu.stanford.nlp.semgraph.SemanticGraphEdge;

/**
 * Standalone Java 11 CoreNLP query-understanding POC.
 *
 * CoreNLP responsibility: tokens, lemmas, POS tags, dependency graph
 *
 * Parser responsibility: map dependency structure into TARGET / FILTER / CONTEXT / MODIFIER / INTENT
 *
 * IMPORTANT: TARGET/FILTER/CONTEXT are linguistic candidates.
 *
 * Only TARGET and FILTER candidates are sent to tenant/site FACET_VALUE resolution. CONTEXT is retained for semantic/compatibility ranking
 * and is never turned into target-side fq.
 */
public class CoreNLPQueryAnalyzer {

	private static StanfordCoreNLP pipeline;

	private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);

	private static final Map<String, String> MODIFIERS = new LinkedHashMap<String, String>();

	private static final Map<String, CompatibilityRule> COMPATIBILITY_RULES = new LinkedHashMap<String, CompatibilityRule>();

	private static final Set<String> NOMINAL_PHRASE_RELATIONS = new LinkedHashSet<String>();

	private static final int MAX_CONSECUTIVE_NOUNS = 4;

	public static void main(String[] args) {
		try {
			System.out.println("Starting CoreNLP standalone query analyzer...");
			init();
			waitForUserInput();
		} catch (Exception e) {
			System.err.println("Fatal error:");
			e.printStackTrace();
			System.exit(1);
		}
	}

	public static void init() {

		long startTime = System.currentTimeMillis();

		initModifiers();
		initCompatibilityRules();
		initNominalPhraseRelations();

		Properties props = new Properties();
		props.setProperty("annotators", "tokenize,ssplit,pos,lemma,depparse");
		props.setProperty("depparse.model", "edu/stanford/nlp/models/parser/nndep/english_UD.gz");
		props.setProperty("ssplit.isOneSentence", "true");

		// Expensive model initialization: exactly once for this JVM.
		pipeline = new StanfordCoreNLP(props);

		long elapsed = System.currentTimeMillis() - startTime;

		System.out.println();
		System.out.println("CoreNLP initialization complete.");
		System.out.println("Initialization time : " + elapsed + " ms");
		System.out.println("Pipeline instance    : " + System.identityHashCode(pipeline));
		System.out.println();
	}

	private static void initModifiers() {
		MODIFIERS.put("cheap", "PRICE_ASC");
		MODIFIERS.put("cheapest", "PRICE_ASC");
		MODIFIERS.put("budget", "PRICE_ASC");
		MODIFIERS.put("affordable", "PRICE_ASC");
		MODIFIERS.put("lowest priced", "PRICE_ASC");
		MODIFIERS.put("least expensive", "PRICE_ASC");

		MODIFIERS.put("best", "QUALITY");
		MODIFIERS.put("top rated", "QUALITY");
		MODIFIERS.put("popular", "QUALITY");

		MODIFIERS.put("trendy", "TREND");
		MODIFIERS.put("trendiest", "TREND");
		MODIFIERS.put("trending", "TREND");
		MODIFIERS.put("fashionable", "TREND");
		MODIFIERS.put("latest", "TREND");
	}

	private static void initCompatibilityRules() {
		addCompatibilityRule("go", false, "with");
		addCompatibilityRule("match", true, "with", "to");
		addCompatibilityRule("pair", true, "with", "to");
		addCompatibilityRule("fit", true, "with", "to", "for");
		addCompatibilityRule("suit", true, "with", "for");
		addCompatibilityRule("complement", true, "with");
		addCompatibilityRule("coordinate", true, "with");
		addCompatibilityRule("wear", false, "with");
		addCompatibilityRule("work", false, "with");
	}

	private static void addCompatibilityRule(String lemma, boolean allowDirectObject, String... allowedPrepositions) {

		CompatibilityRule rule = new CompatibilityRule(allowDirectObject);

		for (String preposition : allowedPrepositions) {
			rule.allowedPrepositions.add(norm(preposition));
		}

		COMPATIBILITY_RULES.put(norm(lemma), rule);
	}

	private static void initNominalPhraseRelations() {
		NOMINAL_PHRASE_RELATIONS.add("amod");
		NOMINAL_PHRASE_RELATIONS.add("compound");
		NOMINAL_PHRASE_RELATIONS.add("nummod");
		NOMINAL_PHRASE_RELATIONS.add("flat");
		NOMINAL_PHRASE_RELATIONS.add("fixed");
	}

	public static void waitForUserInput() throws Exception {

		BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));

		System.out.println("CoreNLP Query Analyzer Ready");
		System.out.println("Type a search query and press ENTER.");
		System.out.println("Type 'exit' to stop the JVM.");
		System.out.println();

		while (true) {

			System.out.print("query> ");
			String query = reader.readLine();

			if (query == null) {
				break;
			}

			query = query.trim();

			if (query.length() == 0) {
				continue;
			}

			if ("exit".equalsIgnoreCase(query)) {
				break;
			}

			try {
				System.out.println("Pipeline instance : " + System.identityHashCode(pipeline));

				long start = System.currentTimeMillis();
				Map<String, Object> result = analyzeQuery(query);
				long elapsed = System.currentTimeMillis() - start;

				System.out.println();
				System.out.println(OBJECT_MAPPER.writeValueAsString(result));
				System.out.println();
				System.out.println("Analysis time : " + elapsed + " ms");
				System.out.println();

			} catch (Exception e) {
				System.err.println("Error analyzing query:");
				e.printStackTrace();
			}
		}

		System.out.println("JVM exiting.");
		System.exit(0);
	}

	public static synchronized void ensureInitialized() {
		if (pipeline == null) {
			init();
		}
	}

	public static Map<String, Object> analyzeQuery(String query) {

		if (pipeline == null) {
			ensureInitialized();
		}
		if (pipeline == null) {
			throw new IllegalStateException("CoreNLP pipeline could not be initialized.");
		}

		CoreDocument document = new CoreDocument(query);
		pipeline.annotate(document);

		Map<String, Object> response = new LinkedHashMap<String, Object>();

		response.put("query", query);

		if (document.sentences().isEmpty()) {
			return buildUncertainResponse(response, new ArrayList<Map<String, Object>>(), new ArrayList<Map<String, Object>>(),
							new ArrayList<Map<String, Object>>(), "PRODUCT_SEARCH", "NO_SENTENCE");
		}

		CoreSentence sentence = document.sentences().get(0);
		SemanticGraph graph = sentence.dependencyParse();

		List<Map<String, Object>> tokens = buildTokenInfo(sentence);
		List<Map<String, Object>> dependencies = buildDependencyInfo(graph);
		List<Map<String, Object>> modifiers = detectModifiers(query);
		String intent = determineIntent(graph, query);

		response.put("intent", intent);

		String tokenValidationError = validateTokenStructure(tokens);

		if (tokenValidationError != null) {
			return buildUncertainResponse(response, tokens, dependencies, modifiers, intent, tokenValidationError);
		}

		Interpretation interpretation = interpretDependencies(graph, modifiers);

		String interpretationError = validateInterpretation(interpretation, intent);

		if (interpretationError != null) {
			return buildUncertainResponse(response, tokens, dependencies, modifiers, intent, interpretationError);
		}

		response.put("intentConfidence", Double.valueOf(1.0));
		response.put("parseStatus", "VALID");
		response.put("structuredQuery", Boolean.TRUE);
		response.put("uncertaintyReason", null);
		response.put("tokens", tokens);
		response.put("dependencies", dependencies);
		response.put("targets", interpretation.targets);
		response.put("filters", interpretation.filters);
		response.put("context", interpretation.context);
		response.put("modifiers", modifiers);
		response.put("interpretationMode", "CORENLP");

		return response;
	}

	private static Interpretation interpretDependencies(SemanticGraph graph, List<Map<String, Object>> modifiers) {

		Interpretation result = new Interpretation();

		IndexedWord target = findPrimaryTarget(graph);

		if (target != null) {
			result.targets.add(buildTargetCandidate(graph, target));

			collectTargetFilters(graph, target, modifiers, result.filters);

			/*
			 * Non-compatibility context directly attached to the target.
			 *
			 * Example: cheap blue cotton socks for my leather shoes
			 *
			 * nmod:for(socks, shoes) nmod:poss(shoes, my)
			 *
			 * "leather shoes" is CONTEXT, not a target-side FILTER.
			 */
			collectTargetRelatedContext(graph, target, result.context);
		}

		collectCompatibilityContext(graph, target, result.context);

		return result;
	}

	private static IndexedWord findPrimaryTarget(SemanticGraph graph) {

		IndexedWord root = graph.getFirstRoot();

		if (root == null) {
			return null;
		}

		// Example: trousers that fit my shirts
		if (isNoun(root.tag())) {
			return root;
		}

		String rootLemma = norm(root.lemma());

		// Example: trousers to go with my tshirt
		// go -> nsubj(trousers)
		if (COMPATIBILITY_RULES.containsKey(rootLemma)) {
			IndexedWord subject = findOutgoingNounByRelationPrefix(graph, root, "nsubj");

			if (subject != null) {
				return subject;
			}
		}

		// Example: find black shoes / get me tops
		IndexedWord object = findOutgoingNounExact(graph, root, "obj");

		if (object != null) {
			return object;
		}

		// Search one grammatical level below the root.
		for (SemanticGraphEdge edge : graph.outgoingEdgeIterable(root)) {

			IndexedWord dependent = edge.getDependent();
			String dependentLemma = norm(dependent.lemma());

			if (COMPATIBILITY_RULES.containsKey(dependentLemma)) {
				IndexedWord subject = findOutgoingNounByRelationPrefix(graph, dependent, "nsubj");

				if (subject != null) {
					return subject;
				}
			}

			object = findOutgoingNounExact(graph, dependent, "obj");

			if (object != null) {
				return object;
			}
		}

		return null;
	}

	private static IndexedWord findOutgoingNounExact(SemanticGraph graph, IndexedWord governor, String relationWanted) {

		for (SemanticGraphEdge edge : graph.outgoingEdgeIterable(governor)) {

			String relation = edge.getRelation().toString();
			IndexedWord dependent = edge.getDependent();

			if (relationWanted.equals(relation) && isNoun(dependent.tag())) {

				return dependent;
			}
		}

		return null;
	}

	private static IndexedWord findOutgoingNounByRelationPrefix(SemanticGraph graph, IndexedWord governor, String relationPrefix) {

		for (SemanticGraphEdge edge : graph.outgoingEdgeIterable(governor)) {

			String relation = edge.getRelation().toString();
			IndexedWord dependent = edge.getDependent();

			boolean relationMatches = relation.equals(relationPrefix) || relation.startsWith(relationPrefix + ":");

			if (relationMatches && isNoun(dependent.tag())) {

				return dependent;
			}
		}

		return null;
	}

	private static Map<String, Object> buildTargetCandidate(SemanticGraph graph, IndexedWord target) {

		Set<IndexedWord> words = new LinkedHashSet<IndexedWord>();

		/*
		 * Recursively preserve noun compounds.
		 *
		 * Examples:
		 *
		 * cotton socks compound(socks, cotton)
		 *
		 * cotton material socks compound(socks, material) compound(material, cotton)
		 *
		 * Do NOT include amod here. Adjectives such as blue, cheap, trendy, etc. remain FILTER/MODIFIER candidates.
		 *
		 * FACET_VALUE resolution remains authoritative before fq.
		 */
		collectTargetPhraseWords(graph, target, words);

		return buildCandidate(words, target.tag());
	}

	private static void collectTargetPhraseWords(SemanticGraph graph, IndexedWord head, Set<IndexedWord> words) {

		if (!words.add(head)) {
			return;
		}

		for (SemanticGraphEdge edge : graph.outgoingEdgeIterable(head)) {

			String relation = edge.getRelation().getShortName();

			if (!"compound".equals(relation) && !"flat".equals(relation) && !"fixed".equals(relation)) {

				continue;
			}

			collectTargetPhraseWords(graph, edge.getDependent(), words);
		}
	}

	private static void collectTargetFilters(SemanticGraph graph, IndexedWord target, List<Map<String, Object>> modifiers,
					List<Map<String, Object>> filters) {

		for (SemanticGraphEdge edge : graph.outgoingEdgeIterable(target)) {

			String relation = edge.getRelation().toString();
			IndexedWord dependent = edge.getDependent();

			if ("amod".equals(relation)) {

				if (!isKnownModifier(dependent, modifiers)) {
					addUniqueCandidate(filters, buildNominalPhrase(graph, dependent));
				}

				continue;
			}

			if ("nmod".equals(relation) || relation.startsWith("nmod:")) {

				if (relation.startsWith("nmod:poss")) {
					continue;
				}

				/*
				 * "socks for my leather shoes":
				 *
				 * nmod:for(socks, shoes) nmod:poss(shoes, my)
				 *
				 * This is secondary usage/context, not a target filter. It is collected separately by collectTargetRelatedContext().
				 *
				 * By contrast:
				 *
				 * tops with light color
				 *
				 * has no possessive dependent and remains a FILTER candidate.
				 */
				if (isPossessiveForContext(graph, relation, dependent)) {

					continue;
				}

				addUniqueCandidate(filters, buildNominalPhrase(graph, dependent));
			}
		}
	}

	/**
	 * Collect secondary context directly attached to the target.
	 *
	 * Current conservative POC rule:
	 *
	 * nmod:for(target, noun) + possessive modifier on noun
	 *
	 * becomes CONTEXT.
	 *
	 * Example: socks for my leather shoes
	 *
	 * This deliberately does not turn every nmod:for into context, because phrases such as "shirts for women" may be legitimate target-side
	 * filters.
	 */
	private static void collectTargetRelatedContext(SemanticGraph graph, IndexedWord target, List<Map<String, Object>> context) {

		for (SemanticGraphEdge edge : graph.outgoingEdgeIterable(target)) {

			String relation = edge.getRelation().toString();

			IndexedWord dependent = edge.getDependent();

			if (!isNoun(dependent.tag())) {
				continue;
			}

			if (!isPossessiveForContext(graph, relation, dependent)) {

				continue;
			}

			addUniqueCandidate(context, buildNominalPhrase(graph, dependent));
		}
	}

	private static boolean isPossessiveForContext(SemanticGraph graph, String relation, IndexedWord noun) {

		if (!"nmod:for".equals(relation)) {
			return false;
		}

		return hasPossessiveModifier(graph, noun);
	}

	private static boolean hasPossessiveModifier(SemanticGraph graph, IndexedWord noun) {

		for (SemanticGraphEdge edge : graph.outgoingEdgeIterable(noun)) {

			String relation = edge.getRelation().toString();

			if ("nmod:poss".equals(relation)) {
				return true;
			}
		}

		return false;
	}

	private static void collectCompatibilityContext(SemanticGraph graph, IndexedWord target, List<Map<String, Object>> context) {

		for (IndexedWord word : graph.vertexListSorted()) {

			String lemma = norm(word.lemma());
			CompatibilityRule rule = COMPATIBILITY_RULES.get(lemma);

			if (rule == null) {
				continue;
			}

			for (SemanticGraphEdge edge : graph.outgoingEdgeIterable(word)) {

				String relation = edge.getRelation().toString();
				IndexedWord noun = edge.getDependent();

				if (!isNoun(noun.tag())) {
					continue;
				}

				if (target != null && noun.index() == target.index()) {
					continue;
				}

				// Example: fit -> obj -> shirts
				if ("obj".equals(relation)) {

					if (rule.allowDirectObject) {
						addUniqueCandidate(context, buildNominalPhrase(graph, noun));
					}

					continue;
				}

				// Example: go -> obl:with -> tshirt
				// Example: match -> obl:to -> shirt
				boolean nominalContextRelation = "obl".equals(relation) || relation.startsWith("obl:") || "nmod".equals(relation)
								|| relation.startsWith("nmod:");

				if (!nominalContextRelation) {
					continue;
				}

				String preposition = extractRelationPreposition(relation);

				if (preposition == null) {
					preposition = findCasePreposition(graph, noun);
				}

				if (preposition != null && !rule.allowedPrepositions.contains(preposition)) {
					continue;
				}

				if (preposition == null && !rule.allowedPrepositions.isEmpty()) {
					continue;
				}

				addUniqueCandidate(context, buildNominalPhrase(graph, noun));
			}
		}
	}

	private static String findCasePreposition(SemanticGraph graph, IndexedWord noun) {

		for (SemanticGraphEdge edge : graph.outgoingEdgeIterable(noun)) {

			if ("case".equals(edge.getRelation().getShortName())) {

				return norm(edge.getDependent().lemma());
			}
		}

		return null;
	}

	private static String extractRelationPreposition(String relation) {

		int position = relation.indexOf(':');

		if (position < 0 || position == relation.length() - 1) {
			return null;
		}

		return norm(relation.substring(position + 1));
	}

	private static Map<String, Object> buildNominalPhrase(SemanticGraph graph, IndexedWord head) {

		Set<IndexedWord> words = new LinkedHashSet<IndexedWord>();
		collectNominalPhraseWords(graph, head, words);
		return buildCandidate(words, head.tag());
	}

	private static void collectNominalPhraseWords(SemanticGraph graph, IndexedWord head, Set<IndexedWord> words) {

		if (!words.add(head)) {
			return;
		}

		for (SemanticGraphEdge edge : graph.outgoingEdgeIterable(head)) {

			String relation = edge.getRelation().getShortName();

			if (!NOMINAL_PHRASE_RELATIONS.contains(relation)) {
				continue;
			}

			collectNominalPhraseWords(graph, edge.getDependent(), words);
		}
	}

	private static Map<String, Object> buildCandidate(Set<IndexedWord> words, String pos) {

		List<IndexedWord> ordered = new ArrayList<IndexedWord>(words);

		ordered.sort(Comparator.comparingInt(IndexedWord::index));

		StringBuilder text = new StringBuilder();

		for (int i = 0; i < ordered.size(); i++) {

			if (i > 0) {
				text.append(' ');
			}

			text.append(ordered.get(i).word());
		}

		Map<String, Object> candidate = new LinkedHashMap<String, Object>();

		candidate.put("text", text.toString());
		candidate.put("startToken", Integer.valueOf(ordered.get(0).index() - 1));
		candidate.put("endToken", Integer.valueOf(ordered.get(ordered.size() - 1).index()));
		candidate.put("pos", pos);

		return candidate;
	}

	private static void addUniqueCandidate(List<Map<String, Object>> candidates, Map<String, Object> candidate) {

		Integer newStart = (Integer) candidate.get("startToken");
		Integer newEnd = (Integer) candidate.get("endToken");

		for (Map<String, Object> existing : candidates) {

			if (newStart.equals(existing.get("startToken")) && newEnd.equals(existing.get("endToken"))) {

				return;
			}
		}

		candidates.add(candidate);
	}

	private static String validateTokenStructure(List<Map<String, Object>> tokens) {

		int consecutiveNouns = 0;
		int totalNouns = 0;

		for (Map<String, Object> token : tokens) {

			String pos = (String) token.get("pos");

			if (isNoun(pos)) {
				totalNouns++;
				consecutiveNouns++;

				if (consecutiveNouns > MAX_CONSECUTIVE_NOUNS) {
					return "TOO_MANY_CONSECUTIVE_NOUNS";
				}
			} else {
				consecutiveNouns = 0;
			}
		}

		// Commercial search queries often contain compounds, categories, and context nouns
		// e.g. "outerwear vest for veterinary clinic staff" or "cotton scrub pants hospital emergency staff"
		if (tokens.size() <= 4 && totalNouns > 3) {
			return "TOO_MANY_NOUNS";
		}

		return null;
	}

	private static String validateInterpretation(Interpretation interpretation, String intent) {

		if (interpretation.targets.isEmpty()) {
			return "TARGET_NOT_IDENTIFIED";
		}

		if (interpretation.targets.size() > 1) {
			return "MULTIPLE_TARGETS";
		}

		if ("COMPATIBILITY".equals(intent) && interpretation.context.isEmpty()) {

			return "COMPATIBILITY_CONTEXT_NOT_IDENTIFIED";
		}

		return null;
	}

	private static String determineIntent(SemanticGraph graph, String query) {

		for (IndexedWord word : graph.vertexListSorted()) {

			String lemma = norm(word.lemma());

			if (COMPATIBILITY_RULES.containsKey(lemma)) {

				if (isVerb(word.tag()) || isStrongCompatibilityLemma(lemma)) {

					return "COMPATIBILITY";
				}
			}
		}

		String normalized = norm(query);

		if (normalized.contains("go with") || normalized.contains("match with") || normalized.contains("matching with")
						|| normalized.contains("match to") || normalized.contains("matching to") || normalized.contains("pair with")
						|| normalized.contains("paired with") || normalized.contains("fit with") || normalized.contains("fits with")
						|| normalized.contains("wear with") || normalized.contains("works with")) {

			return "COMPATIBILITY";
		}

		if (containsPriceModifier(normalized)) {
			return "PRICE_SEARCH";
		}

		return "PRODUCT_SEARCH";
	}

	private static boolean isStrongCompatibilityLemma(String lemma) {

		return "match".equals(lemma) || "fit".equals(lemma) || "pair".equals(lemma) || "suit".equals(lemma) || "complement".equals(lemma)
						|| "coordinate".equals(lemma);
	}

	private static boolean containsPriceModifier(String normalizedQuery) {

		return containsPhrase(normalizedQuery, "cheap") || containsPhrase(normalizedQuery, "cheapest")
						|| containsPhrase(normalizedQuery, "budget") || containsPhrase(normalizedQuery, "affordable")
						|| containsPhrase(normalizedQuery, "lowest priced") || containsPhrase(normalizedQuery, "least expensive");
	}

	private static List<Map<String, Object>> detectModifiers(String query) {

		String normalized = norm(query);

		List<Map<String, Object>> result = new ArrayList<Map<String, Object>>();

		List<Map.Entry<String, String>> entries = new ArrayList<Map.Entry<String, String>>(MODIFIERS.entrySet());

		entries.sort(new Comparator<Map.Entry<String, String>>() {
			@Override
			public int compare(Map.Entry<String, String> a, Map.Entry<String, String> b) {

				return Integer.compare(b.getKey().length(), a.getKey().length());
			}
		});

		for (Map.Entry<String, String> entry : entries) {

			if (!containsPhrase(normalized, entry.getKey())) {
				continue;
			}

			Map<String, Object> modifier = new LinkedHashMap<String, Object>();

			modifier.put("text", entry.getKey());
			modifier.put("type", entry.getValue());
			result.add(modifier);
		}

		return result;
	}

	private static boolean isKnownModifier(IndexedWord word, List<Map<String, Object>> modifiers) {

		String text = norm(word.word());
		String lemma = norm(word.lemma());

		for (Map<String, Object> modifier : modifiers) {

			String modifierText = norm((String) modifier.get("text"));

			if (modifierText.equals(text) || modifierText.equals(lemma)) {

				return true;
			}
		}

		return false;
	}

	private static List<Map<String, Object>> buildTokenInfo(CoreSentence sentence) {

		List<Map<String, Object>> result = new ArrayList<Map<String, Object>>();

		for (CoreLabel token : sentence.tokens()) {

			Map<String, Object> item = new LinkedHashMap<String, Object>();

			item.put("index", Integer.valueOf(token.index() - 1));
			item.put("text", token.word());
			item.put("lemma", token.lemma());
			item.put("pos", token.tag());
			result.add(item);
		}

		return result;
	}

	private static List<Map<String, Object>> buildDependencyInfo(SemanticGraph graph) {

		List<Map<String, Object>> result = new ArrayList<Map<String, Object>>();

		for (SemanticGraphEdge edge : graph.edgeIterable()) {

			Map<String, Object> item = new LinkedHashMap<String, Object>();

			item.put("relation", edge.getRelation().toString());
			item.put("governor", edge.getGovernor().word());
			item.put("governorIndex", Integer.valueOf(edge.getGovernor().index() - 1));
			item.put("dependent", edge.getDependent().word());
			item.put("dependentIndex", Integer.valueOf(edge.getDependent().index() - 1));

			result.add(item);
		}

		return result;
	}

	private static Map<String, Object> buildUncertainResponse(Map<String, Object> response, List<Map<String, Object>> tokens,
					List<Map<String, Object>> dependencies, List<Map<String, Object>> modifiers, String intent, String reason) {

		response.put("intent", intent);
		response.put("intentConfidence", Double.valueOf(0.0));
		response.put("parseStatus", "UNCERTAIN");
		response.put("structuredQuery", Boolean.FALSE);
		response.put("uncertaintyReason", reason);
		response.put("tokens", tokens);
		response.put("dependencies", dependencies);

		// Don't let downstream code consume failed structure.
		response.put("targets", new ArrayList<Object>());
		response.put("filters", new ArrayList<Object>());
		response.put("context", new ArrayList<Object>());

		response.put("modifiers", modifiers);
		response.put("interpretationMode", "CORENLP");

		return response;
	}

	private static boolean isNoun(String pos) {
		if (pos == null) {
			return false;
		}

		return pos.startsWith("NN") || "NOUN".equals(pos) || "PROPN".equals(pos);
	}

	private static boolean isVerb(String pos) {
		if (pos == null) {
			return false;
		}

		return pos.startsWith("VB") || "VERB".equals(pos);
	}

	private static boolean containsPhrase(String source, String phrase) {

		String normalizedSource = " " + norm(source) + " ";
		String normalizedPhrase = " " + norm(phrase) + " ";

		return normalizedSource.contains(normalizedPhrase);
	}

	private static String norm(String value) {
		if (value == null) {
			return "";
		}

		return value.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").trim();
	}

	private static class CompatibilityRule {

		private final boolean allowDirectObject;
		private final Set<String> allowedPrepositions = new LinkedHashSet<String>();

		private CompatibilityRule(boolean allowDirectObject) {
			this.allowDirectObject = allowDirectObject;
		}
	}

	private static class Interpretation {

		private final List<Map<String, Object>> targets = new ArrayList<Map<String, Object>>();

		private final List<Map<String, Object>> filters = new ArrayList<Map<String, Object>>();

		private final List<Map<String, Object>> context = new ArrayList<Map<String, Object>>();
    }
}
