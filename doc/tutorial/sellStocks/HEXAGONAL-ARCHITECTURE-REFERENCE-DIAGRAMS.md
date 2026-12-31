---
description: The original source of Hexagonal Architecture and two community diagrams that help teach it.
---

# Hexagonal Architecture — Reference Sources and Diagrams

This companion to the [Sell Stock Tutorial](SELL-STOCK-TUTORIAL.md) presents the original source of Hexagonal Architecture together with two community diagrams that help visualize and teach the architectural style. For HexaStock's current dependency map, see [Stage 4](SELL-STOCK-04-HTTP-AND-PORTS.md#map-the-packages-to-responsibilities).

---

## The Original Source: Alistair Cockburn

In his 2005 article, Alistair Cockburn describes **Ports and Adapters** as a way to separate the application inside from technologies outside it. A port expresses a conversation with the application. An adapter translates between that conversation and a particular technology. For example, a test and an HTTP controller can both drive a sale.

This tutorial and the HexaStock codebase treat Cockburn's article as the primary conceptual source and historical foundation for the architectural style they describe. The community diagrams that follow are later explanatory interpretations that help visualize and teach the idea; they do not replace the original work.

> **Primary source**
>
> Cockburn, Alistair. "Hexagonal Architecture (Ports and Adapters)." *alistair.cockburn.us*, 2005.
> <https://alistair.cockburn.us/hexagonal-architecture/>

---

## Community Diagram: Simplified Teaching View (Tom Hombergs)

![Hexagonal architecture by Tom Hombergs: web and external adapters surround the application core through input and output ports](../../../.gitbook/assets/tom-hombergs-hexagonal-architecture.png)

[Open the original image at full size](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/.gitbook/assets/tom-hombergs-hexagonal-architecture.png)

> *Image credit:*
> *Diagram by **Tom Hombergs**, reproduced for educational purposes with proper attribution.*
> *Sources:*
> *– Article: [Hexagonal Architecture with Java and Spring](https://reflectoring.io/spring-hexagonal/)*
> *– Reference implementation: [BuckPal – A Hexagonal Architecture Example](https://github.com/thombergs/buckpal)*

In this drawing, a driving adapter invokes an input port. A driven adapter implements an output port. Read the arrows carefully. An adapter can depend on an application interface in the source code even when the application calls the adapter at runtime. The explicit inward **source dependency rule** appears in [Martin’s account of Clean Architecture](https://blog.cleancoder.com/uncle-bob/2012/08/13/the-clean-architecture.html). HexaStock applies that idea to the boundaries shown here.

---

## Community Diagram: Expanded Architectural Interpretation (Herberto Graça)

![Expanded architecture diagram by Herberto Graça showing application layers, ports and adapters](../../../.gitbook/assets/herberto-graca-explicit-architecture.png)

[Open the original image at full size](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/.gitbook/assets/herberto-graca-explicit-architecture.png)

> *Image credit:*
> *Diagram by **Herberto Graça**, reproduced for educational purposes with proper attribution.*
> *Source: [Explicit Architecture #01: DDD, Hexagonal, Onion, Clean, CQRS, … How I put it all together](https://herbertograca.com/2017/11/16/explicit-architecture-01-ddd-hexagonal-onion-clean-cqrs-how-i-put-it-all-together/)*

Graça combines ports and adapters with DDD, Onion, Clean Architecture and CQRS. Use the picture to identify possible collaborators. HexaStock does not implement every component in it, and the number of boxes tells us nothing about throughput.

---

## Foundational and Community References

1. **Cockburn, Alistair.** "Hexagonal Architecture (Ports and Adapters)." *alistair.cockburn.us*, 2005. <https://alistair.cockburn.us/hexagonal-architecture/> — **The original article that introduced the architectural style.**
2. **Hombergs, Tom.** *Get Your Hands Dirty on Clean Architecture.* Packt Publishing, 2019. Reference implementation: [BuckPal](https://github.com/thombergs/buckpal).
3. **Graça, Herberto.** "DDD, Hexagonal, Onion, Clean, CQRS, … How I Put It All Together." *herbertograca.com*, 2017. <https://herbertograca.com/2017/11/16/explicit-architecture-01-ddd-hexagonal-onion-clean-cqrs-how-i-put-it-all-together/>

---

[Learning path](SELL-STOCK-TUTORIAL.md) · [Back to Stage 4](SELL-STOCK-04-HTTP-AND-PORTS.md)
