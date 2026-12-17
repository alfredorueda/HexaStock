# Specification-driven development with AI

Specifications can make an implementation task easier to explain, review, and verify. An AI assistant can use that context to propose code and tests. The resulting artifacts still require independent checks: precise inputs reduce some ambiguity, but do not guarantee correct output.

![The review loop: specify, generate, run the checks, review independently, then commit or go round again](../../../.gitbook/assets/sdd-review-loop.png)

[Open the full-size diagram (SVG)](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/tutorial/specificationDrivenAI/diagrams/Rendered/sdd-review-loop.svg)

This chapter is a practical learning route, using HexaStock's current `main` as its public example. Start after the [sell-stock tutorial](../sellStocks/SELL-STOCK-TUTORIAL.md); no particular AI product is required.

<table data-view="cards">
<thead>
<tr>
<th></th>
<th></th>
<th></th>
<th data-hidden data-card-target data-type="content-ref"></th>
</tr>
</thead>
<tbody>
<tr>
<td><strong>1. Specify a small change</strong></td>
<td>A bounded task with independently calculated expectations.</td>
<td>25–35 min</td>
<td><a href="01-SPECIFY-A-SMALL-CHANGE.md">01-SPECIFY-A-SMALL-CHANGE.md</a></td>
</tr>
<tr>
<td><strong>2. Reconcile specifications</strong></td>
<td>A map from claims to source and test evidence.</td>
<td>25 min</td>
<td><a href="02-RECONCILE-SPECIFICATIONS.md">02-RECONCILE-SPECIFICATIONS.md</a></td>
</tr>
<tr>
<td><strong>3. Evolve and evaluate</strong></td>
<td>An experiment that measures benefits and limitations.</td>
<td>25–35 min</td>
<td><a href="03-EVOLVE-AND-EVALUATE.md">03-EVOLVE-AND-EVALUATE.md</a></td>
</tr>
</tbody>
</table>

Start with [stage 1: specify a small change](01-SPECIFY-A-SMALL-CHANGE.md). Stop after any stage and keep its deliverable. Students can complete the same work manually before comparing an assisted attempt.

## What this case establishes

The original chapter described consulting experience with specification-led implementation. That experience motivates the method; it is not a controlled benchmark. The public repository permits inspection of artifacts and reproduction of tests, but does not establish which tool authored each file, reproduce private consulting sessions, or prove production suitability.

The practical proposition is modest: use concrete requirements, clear boundaries, and executable checks to make candidate implementations easier to assess. Human and generated implementations both benefit from that discipline. Model capabilities, engineering judgment, and operational context also affect the outcome.

## Further reading

* Kent Beck, *Test Driven Development: By Example* (2002): small failing tests and incremental implementation.
* Eric Evans, *Domain-Driven Design* (2003): domain language and modeling boundaries.
* [Architecture decisions](../../architecture/adr/README.md): decisions actually represented in this project.
* [Testing strategy](../TESTING-STRATEGY.md): what the current checks verify.
* [Rich and anemic models](../richVsAnemicDomainModel/RICH_VS_ANEMIC_DOMAIN_MODEL_TUTORIAL.md): a separate exercise in rule ownership.

[Book home](../../BOOK-HOME.md)
