    public void run(String @NotNull ... args) {
        Long count = entityManager.createQuery("SELECT COUNT(m) FROM MenstrualRecord m WHERE m.userId IN (1, 2, 3)", Long.class).getSingleResult();
        if (count >= 130) {
            return;
        }

        LocalDate start = LocalDate.of(2026, 1, 19);
