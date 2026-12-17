# Rich and anemic models: where should the rules live?

A rich domain model places behavior alongside the data it governs. An anemic model mainly carries data while other code performs the operations. The useful design question is where a rule has one clear owner and how every relevant caller uses it.

![Three designs for one eligibility rule: the lot owns it, a shared policy owns it, or each caller copies it and the copies drift](../../../.gitbook/assets/rva-where-rules-live.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/tutorial/richVsAnemicDomainModel/diagrams/Rendered/rva-where-rules-live.svg)

This tutorial starts from **`main`** and then develops a clearly marked extension exercise. Settlement, reservations, fees and their proposed endpoints are not implemented in the baseline. No experimental branch checkout or branch test-result comparison is needed.

## A gradual route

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
<td><strong>1. Inspect the current sale</strong></td>
<td>Which object makes each decision?</td>
<td>Output: a responsibility map.</td>
<td><a href="01-CURRENT-MODEL.md">01-CURRENT-MODEL.md</a></td>
</tr>
<tr>
<td><strong>2. Diagnose duplicated rules</strong></td>
<td>How can two callers disagree?</td>
<td>Output: a counterexample and a shared rule.</td>
<td><a href="02-RULE-DRIFT.md">02-RULE-DRIFT.md</a></td>
</tr>
<tr>
<td><strong>3. Specify a richer extension</strong></td>
<td>How do time, reservation and fees interact?</td>
<td>Output: acceptance examples.</td>
<td><a href="03-SETTLEMENT-EXERCISE.md">03-SETTLEMENT-EXERCISE.md</a></td>
</tr>
<tr>
<td><strong>4. Test the comparison fairly</strong></td>
<td>What evidence supports the design claim?</td>
<td>Output: a test plan and review argument.</td>
<td><a href="04-VERIFICATION.md">04-VERIFICATION.md</a></td>
</tr>
</tbody>
</table>

For beginners, complete lessons 1 and 2 first. Lessons 3 and 4 are optional advanced work after understanding the baseline FIFO algorithm.

## What a comparison can establish

A deliberately incorrect formula demonstrates a defect, not that every service-based model must fail. Rich models can also duplicate rules, expose mutable state or validate incompletely. Conversely, a service-oriented design can centralize a policy and test it consistently.

Keep the same requirements and meaningful observations when comparing designs. Different endpoints or different test suites do not support an uncontrolled claim that one architectural label caused every observed failure.

## Further reading

- Martin Fowler, [Anemic Domain Model](https://martinfowler.com/bliki/AnemicDomainModel.html), and *Patterns of Enterprise Application Architecture*, 2002, for the distinction between Domain Model and Transaction Script.
- Eric Evans, *Domain-Driven Design*, 2003, and Vaughn Vernon, *Implementing Domain-Driven Design*, 2013, for invariants and aggregate boundaries.
- [HexaStock architecture comparison](../../architecture/DDD-HEXAGONAL-ONION-CLEAN-COMPARATIVE-STUDY.md), for separating modeling choices from dependency structure.
- [Diagram sources](https://github.com/alfredorueda/HexaStock/tree/main/doc/tutorial/richVsAnemicDomainModel/diagrams). Captions distinguish current code from hypothetical designs.
