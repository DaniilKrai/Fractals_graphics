# Benchmark Results

Generated at: 2026-04-22T23:48:20.892661

## Configuration

- Width: 1920
- Height: 1080
- Iteration count: 2000000
- Seed: 32.123531
- Measured runs per thread count: 3
- Warm-up runs per thread count: 1
- Output directory: `build/benchmark`
- Functions: `swirl:1.0,horseshoe:0.8,spherical:0.7,sinusoidal:0.5,polar:0.4`
- Affine transforms: 3 fixed transforms
- Time includes render and PNG writing.

## Results

| Threads | Run 1 (ms) | Run 2 (ms) | Run 3 (ms) | Median (ms) | Speedup vs 1 thread |
|---------|------------|------------|------------|-------------|---------------------|
| 1 | 181 | 145 | 143 | 145 | 1.00x |
| 2 | 171 | 153 | 150 | 153 | 0.95x |
| 4 | 191 | 145 | 148 | 148 | 0.98x |
| 8 | 203 | 265 | 233 | 233 | 0.62x |

## Summary

На этом запуске многопоточный режим не ускорил рендер. Возможные причины: overhead создания задач, merge локальных буферов, PNG writing и bounds pass остаются однопоточными.
