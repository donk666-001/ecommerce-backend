    public void run(String @NotNull ... args) {
        Long count = entityManager.createQuery("SELECT COUNT(s) FROM SleepRecord s WHERE s.userId IN (1, 2, 3)", Long.class).getSingleResult();
        if (count >= 35) {
            return;
        }

        List<SleepRecord> records = List.of(
