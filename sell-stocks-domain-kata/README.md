# Sell Stocks Domain Kata: self-paced exercises

Four short exercises that build the same small piece of software in four different ways: selling shares with FIFO cost basis. They are independent of the HexaStock code. Exercises 1 and 2 start from an empty folder, Exercise 3 from the prepared Copilot workspace, and Exercise 4 from your Exercise 2 domain.

![Four exercises build one sale, then lead to HexaStock's hexagon](../.gitbook/assets/kata-four-exercises.png)

[Open the full-size roadmap (SVG)](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/sell-stocks-domain-kata/diagrams/Rendered/kata-four-exercises.svg)

| Exercise | You build… | You learn… |
|---|---|---|
| [1. Build it from a prompt](https://github.com/alfredorueda/HexaStock/blob/main/sell-stocks-domain-kata/docs/self-paced-assignments/exercise-1-self-paced-assignment.pdf) | The sale, from a vague brief | Why an incomplete brief gives you code that passes its own tests and is still wrong |
| [2. Build it from specifications](https://github.com/alfredorueda/HexaStock/blob/main/sell-stocks-domain-kata/docs/self-paced-assignments/exercise-2-self-paced-assignment.pdf) | The sale from a spec, then *buy* from a spec you write | Specification first: acceptance criteria → tests → code |
| [3. Build it with a durable working method](https://github.com/alfredorueda/HexaStock/blob/main/sell-stocks-domain-kata/docs/self-paced-assignments/exercise-3-self-paced-assignment.pdf) | The same domain, with planner, implementer and reviewer agents | A plan you approve, and a review by someone who did not write the code |
| [4. REST API and persistence](https://github.com/alfredorueda/HexaStock/blob/main/sell-stocks-domain-kata/docs/self-paced-assignments/exercise-4-self-paced-assignment.pdf) | A Spring Boot 4 API with JPA and H2 around your domain | Feature first with layers inside, as in LAI. HexaStock then puts a hexagon inside the feature |

**In DSI:** the lab work is Exercises 2 and 4. Exercises 1 and 3 are not required.

**Inputs:** the [sell-stocks specification](https://github.com/alfredorueda/HexaStock/blob/main/sell-stocks-domain-kata/docs/self-paced-assignments/spec/sell-stocks-spec.md) and its [class diagram](https://github.com/alfredorueda/HexaStock/blob/main/sell-stocks-domain-kata/docs/self-paced-assignments/spec/domain-class-diagram.puml). Exercise 3 also uses the [Copilot workspace](https://github.com/alfredorueda/HexaStock/blob/main/sell-stocks-domain-kata/docs/self-paced-assignments/exercise-3-copilot-workspace/README.md).

**Platform:** Java 25, Maven and JUnit 6 (JUnit Jupiter). Exercise 4 adds Spring Boot 4.2. Python works for exercises 1 and 2.

**Where the kata meets HexaStock:** the kata's `Portfolio`, `Holding`, `Lot` and `SellResult` are in HexaStock's `portfolio.domain` package. `Money`, `Price`, `ShareQuantity` and `Ticker` are in `shared.domain`. One difference: in the kata, selling the last share removes the holding. In HexaStock the empty holding stays.

**Next:** compare your Exercise 4 with [Stage 4 of the sell tutorial](../doc/tutorial/sellStocks/SELL-STOCK-04-HTTP-AND-PORTS.md), where HexaStock puts a hexagon inside the feature.

<details>

<summary>For maintainers: rebuild the PDFs</summary>

The PDFs are built from Markdown. To change one, edit [the sources](https://github.com/alfredorueda/HexaStock/blob/main/sell-stocks-domain-kata/docs/self-paced-assignments/source/README.md) and run `render.sh`.

</details>
