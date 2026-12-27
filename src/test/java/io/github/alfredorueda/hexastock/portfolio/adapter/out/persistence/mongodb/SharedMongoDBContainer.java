package io.github.alfredorueda.hexastock.portfolio.adapter.out.persistence.mongodb;

import org.testcontainers.mongodb.MongoDBContainer;

/**
 * Shared singleton MongoDB container for Mongo adapter tests.
 */
public final class SharedMongoDBContainer {

    public static final MongoDBContainer INSTANCE =
            new MongoDBContainer("mongo:7.0.31").withReplicaSet();

    static {
        INSTANCE.start();
    }

    private SharedMongoDBContainer() {
    }
}
