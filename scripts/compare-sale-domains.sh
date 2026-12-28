#!/usr/bin/env bash
# Reproduce the book's comparison without switching branches or using target/classes.
set -euo pipefail
cd "$(dirname "$0")/.."
hexagonal=ceec5aec18dd8d3bb3e279580a581dfb169c75dc
layered=1e6e52cc6478c8504025db1faa42fe75371d2427
package=io/github/alfredorueda/hexastock
src=src/main/java/$package
tests=src/test/java/$package

for revision in "$hexagonal" "$layered"; do
    if ! git cat-file -e "$revision^{commit}" 2>/dev/null; then
        echo "Missing $revision. Run this in a full Git clone with both branches' history." >&2
        exit 1
    fi
done

work=$(mktemp -d)
trap 'rm -rf -- "$work"' EXIT
# Maven only supplies the three jars. Each javac/java invocation sets its own classpath.
copy_jar() {
    ./mvnw -B -ntp -q dependency:copy "-Dartifact=$1" "-DoutputDirectory=$work"
}
copy_jar org.junit.platform:junit-platform-console-standalone:6.1.3
copy_jar jakarta.persistence:jakarta.persistence-api:3.2.0
copy_jar org.hibernate.orm:hibernate-core:7.4.18.Final
junit="$work/junit-platform-console-standalone-6.1.3.jar"
mapping="$work/jakarta.persistence-api-3.2.0.jar:$work/hibernate-core-7.4.18.Final.jar"

compare() (
    name=$1
    revision=$2
    echo "=== $name ($revision) ==="
    mkdir "$work/$name"
    git archive "$revision" "$src/portfolio/domain" "$src/shared/domain" \
        "$tests/portfolio/domain/PortfolioTest.java" "$tests/TestLevel.java" \
        "$tests/SpecificationRef.java" "$tests/SpecificationRefs.java" |
        LC_ALL=C tar -x -C "$work/$name"
    cd "$work/$name"
    mkdir empty classes
    find "$src/portfolio/domain" "$src/shared/domain" -name '*.java' > sources.txt
    # Git Bash changes this list into a Windows classpath only if the first part has a slash.
    test_cp="./classes:$junit"

    # 1. Can javac build the production code with only the JDK?
    if javac -proc:none -cp empty -d classes @sources.txt 2>diagnostics; then
        echo "JDK only: compiled."
        if [[ $name == layered ]]; then
            echo "Unexpected success. Check the teaching snapshot." >&2
            exit 1
        fi
    else
        if [[ $name != layered ]] || ! grep -q 'import jakarta.persistence' diagnostics ||
                ! grep -q 'import org.hibernate.annotations' diagnostics; then
            cat diagnostics >&2
            exit 1
        fi
        echo "JDK only: missing mapping types, as expected."
        grep -m1 'import jakarta.persistence' diagnostics
        grep -m1 'import org.hibernate.annotations' diagnostics
        # The second compilation must succeed. Any unrelated error fails the experiment.
        javac -proc:none -cp "$mapping" -d classes @sources.txt
        test_cp="$test_cp:$mapping"
        echo "With JPA and Hibernate on the compiler classpath: compiled."
    fi

    # 2. Compile the existing test, then leave both mapping jars off the runtime classpath.
    javac -proc:none -cp "$test_cp" -d classes "$tests"/SpecificationRef{,s}.java \
        "$tests/TestLevel.java" "$tests/portfolio/domain/PortfolioTest.java"
    echo "Running PortfolioTest with only the compiled classes and JUnit."
    echo "JUnit containers below are test groups. Docker is not used."
    java -jar "$junit" execute --disable-ansi-colors --disable-banner --details=summary \
        --class-path classes --select-class io.github.alfredorueda.hexastock.portfolio.domain.PortfolioTest \
        --fail-if-no-tests
)

compare hexagonal "$hexagonal"
compare layered "$layered"
