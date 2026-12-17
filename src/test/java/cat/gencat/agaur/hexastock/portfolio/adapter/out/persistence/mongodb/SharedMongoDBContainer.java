package cat.gencat.agaur.hexastock.portfolio.adapter.out.persistence.mongodb;

import org.testcontainers.mongodb.MongoDBContainer;

/**
 * Shared singleton MongoDB container for Mongo adapter tests.
 */
public final class SharedMongoDBContainer {

    public static final MongoDBContainer INSTANCE =
            new MongoDBContainer("mongo:7.0.12").withReplicaSet();

    static {
        INSTANCE.start();
    }

    private SharedMongoDBContainer() {
    }
}
