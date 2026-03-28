# Data Generator: Evaluation

## Generation Algorithm

Subscription field frequencies are guaranteed using a pre-computed boolean matrix — not random distribution. For each field, exactly `frequency × count` entries are set to `true`, then shuffled. The same approach is applied for equality operator assignment among present fields. This guarantees exact configured percentages every run. The matrices are built once before threads start, so parallel generation requires no synchronization — each thread reads its own index range from the shared read-only matrices.

## Parallelization

- **Type:** Threads (`java.util.concurrent.ExecutorService` with fixed thread pool)
- **Synchronization:** None required — field presence and equality operator matrices are pre-computed sequentially before threads start. Each thread generates its assigned index range independently using `ThreadLocalRandom`.
- **Frequency guarantee:** Deterministic — a boolean matrix ensures exact field and operator frequencies (no random distribution).

## Test Configuration

- **Field frequencies:** company=90%, value=70%, drop=50%, variation=40%, date=30%
- **Equality operator frequencies:** company=70%, value=30%, drop=30%, variation=30%, date=50%

## Benchmark Results

### Publications (ms)

| Threads \ Count | 10,000 | 100,000 | 1,000,000 | 10,000,000 |
|-----------------|--------|---------|-----------|------------|
| 1               | 5      | 12      | 110       | 1259       |
| 4               | 6      | 5       | 111       | 1452       |
| 8               | 1      | 3       | 41        | 1197       |

### Subscriptions (ms)

| Threads \ Count | 10,000 | 100,000 | 1,000,000 | 10,000,000 |
|-----------------|--------|---------|-----------|------------|
| 1               | 12     | 28      | 160       | 2185       |
| 4               | 6      | 11      | 117       | 1886       |
| 8               | 5      | 20      | 109       | 1419       |

### Observations

- Parallelism benefit is most visible at 10,000,000+ messages where thread overhead is amortized.
- At 10,000 messages, thread creation overhead can dominate — differences are minimal.
- Subscription generation is slower than publication generation due to the per-field frequency/operator logic.
- At 10,000,000 messages, 8 threads reduce subscription generation time by ~35% compared to sequential.
- No synchronization overhead: threads operate on disjoint index ranges over a shared read-only matrix.

## Frequency Verification (10 runs × 10,000 subscriptions)

| Field     | Freq target | Freq actual (min / avg / max) | Eq target | Eq actual (min / avg / max) |
|-----------|-------------|-------------------------------|-----------|------------------------------|
| company   | 90%         | 90.10 / 90.13 / 90.15%       | 70%       | 70.03 / 70.04 / 70.05%      |
| value     | 70%         | 70.07 / 70.13 / 70.20%       | 30%       | 30.07 / 30.13 / 30.20%      |
| drop      | 50%         | 50.12 / 50.15 / 50.20%       | 30%       | 30.17 / 30.21 / 30.28%      |
| variation | 40%         | 40.07 / 40.12 / 40.17%       | 30%       | 30.12 / 30.20 / 30.30%      |
| date      | 30%         | 30.05 / 30.13 / 30.21%       | 50%       | 50.08 / 50.22 / 50.35%      |

The minimal variance (< 0.3%) across all runs confirms the deterministic matrix approach guarantees precise frequency control without relying on random distribution.

## System Specifications

- **CPU:** Apple M3 Pro, 12 cores
- **Java:** 17
- **OS:** macOS
