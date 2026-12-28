package ru.sfedu.autosport.history;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import ru.sfedu.autosport.exception.HistoryException;

/**
 * Test double repositories used by history and service tests.
 */
public final class TestHistoryRepositories {

    private TestHistoryRepositories() {
    }

    /**
     * Repository that always fails storage operations as if MongoDB were unavailable.
     */
    public static class FailingHistoryRepository implements HistoryRepository {

        private final AtomicInteger saveCalls = new AtomicInteger();

        public int getSaveCalls() {
            return saveCalls.get();
        }

        @Override
        public HistoryContent save(HistoryContent content) {
            saveCalls.incrementAndGet();
            throw new HistoryException("MongoDB is unavailable");
        }

        @Override
        public Optional<HistoryContent> findById(String id) {
            throw new HistoryException("MongoDB is unavailable");
        }

        @Override
        public List<HistoryContent> findAll() {
            throw new HistoryException("MongoDB is unavailable");
        }

        @Override
        public List<HistoryContent> findLatest(int limit) {
            throw new HistoryException("MongoDB is unavailable");
        }

        @Override
        public List<HistoryContent> findByClassName(String className) {
            throw new HistoryException("MongoDB is unavailable");
        }

        @Override
        public List<HistoryContent> findByObjectId(long objectId) {
            throw new HistoryException("MongoDB is unavailable");
        }

        @Override
        public List<HistoryContent> findByClassNameAndObjectId(String className, long objectId) {
            throw new HistoryException("MongoDB is unavailable");
        }

        @Override
        public List<HistoryContent> findByMethodName(String methodName) {
            throw new HistoryException("MongoDB is unavailable");
        }

        @Override
        public List<HistoryContent> findByStatus(HistoryStatus status) {
            throw new HistoryException("MongoDB is unavailable");
        }

        @Override
        public List<HistoryContent> findByActor(String actor) {
            throw new HistoryException("MongoDB is unavailable");
        }

        @Override
        public List<HistoryContent> findByDateRange(LocalDateTime from, LocalDateTime to) {
            throw new HistoryException("MongoDB is unavailable");
        }

        @Override
        public long count() {
            throw new HistoryException("MongoDB is unavailable");
        }

        @Override
        public boolean deleteById(String id) {
            throw new HistoryException("MongoDB is unavailable");
        }

        @Override
        public void deleteAll() {
            throw new HistoryException("MongoDB is unavailable");
        }
    }
}
