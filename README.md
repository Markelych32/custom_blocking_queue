# 🚀 Custom Blocking Queue

Учебный проект, демонстрирующий **три реализации потокобезопасной блокирующей очереди** на Java
с использованием различных механизмов синхронизации.

---

## 📖 Теория

### Что такое блокирующая очередь?

**Блокирующая очередь (Blocking Queue)** — это потокобезопасная структура данных, работающая по принципу **FIFO** (First In — First Out), которая:

- ⏸️ **Блокирует поток-производитель** (`enqueue`) при попытке добавить элемент в **заполненную** очередь — поток засыпает и ждёт, пока не появится свободное место
- ⏸️ **Блокирует поток-потребитель** (`dequeue`) при попытке извлечь элемент из **пустой** очереди — поток засыпает и ждёт, пока не появится элемент

Это основной примитив для реализации паттерна **Producer-Consumer** (Производитель-Потребитель).

### Паттерн Producer-Consumer

```
┌──────────────┐      ┌─────────────────────┐      ┌──────────────┐
│  🏭 Producer │─────▶│  📦 Blocking Queue  │─────▶│  🛒 Consumer │
│  (поток 1)   │      │  [A] [B] [C] [D]    │      │  (поток 2)   │
└──────────────┘      └─────────────────────┘      └──────────────┘
   enqueue()              capacity = N               dequeue()
   блокируется,                                      блокируется,
   если size == N                                    если size == 0
```

**Производители** генерируют данные и помещают в очередь, а **потребители** извлекают и обрабатывают их. Очередь выступает **буфером**, развязывая скорости работы потоков.

### Механизмы синхронизации в Java

| Механизм | Класс | Суть |
|----------|-------|------|
| `synchronized` + `wait/notify` | `Object` | Встроенный монитор Java. Простейший способ синхронизации |
| `ReentrantLock` + `Condition` | `java.util.concurrent.locks` | Явная блокировка с раздельными условиями ожидания |
| `ReentrantReadWriteLock` | `java.util.concurrent.locks` | Разделение на read-lock и write-lock для оптимизации чтения |

---

## 🏗️ Архитектура проекта

### Интерфейс

```java
public interface CustomBLockingQueue<T> {
    void enqueue(@NotNull T element);  // добавить элемент (блокирует при переполнении)
    @NotNull T dequeue();              // извлечь элемент (блокирует при пустой очереди)
    int size();                        // текущий размер очереди
}
```

### Три реализации

#### 1️⃣ `SynchronizedBlockingQueue` — synchronized + wait/notifyAll

Использует встроенный монитор Java через ключевое слово `synchronized`.

```java
synchronized (lock) {
    while (list.size() == capacity) {
        lock.wait();       // поток засыпает, отпуская монитор
    }
    list.addLast(element);
    lock.notifyAll();      // будим все ожидающие потоки
}
```

✅ Простая и понятная реализация
❌ `notifyAll()` будит **все** потоки (и производителей, и потребителей), даже если нужно разбудить только одну группу

#### 2️⃣ `LockBLockingQueue` — ReentrantLock + Condition

Использует явную блокировку `ReentrantLock` с **двумя отдельными Condition**:

- `queueIsEmpty` — для ожидания потребителями появления элементов
- `queueIsOverflowed` — для ожидания производителями свободного места

```java
lock.lock();
try {
    while (list.size() == capacity) {
        queueIsOverflowed.await();   // ждём именно по условию переполнения
    }
    list.addLast(element);
    queueIsEmpty.signalAll();        // будим только потребителей
} finally {
    lock.unlock();
}
```

✅ Раздельные условия — будим только нужную группу потоков
✅ Fair-режим (`new ReentrantLock(true)`) — потоки обслуживаются в порядке ожидания
❌ Чуть сложнее в реализации, обязателен `try-finally`

#### 3️⃣ `ReadWriteLockBlockingQueue` — ReentrantReadWriteLock

Использует `ReentrantReadWriteLock`, разделяя блокировки на:

- **Write Lock** — для `enqueue()` и `dequeue()` (эксклюзивный доступ)
- **Read Lock** — для `size()` (разделяемый доступ, несколько потоков могут читать одновременно)

```java
// size() — несколько потоков читают параллельно
readLock.lock();
try {
    return list.size();
} finally {
    readLock.unlock();
}
```

✅ Оптимизация для сценариев с частым чтением — `size()` не блокирует другие читающие потоки
✅ Раздельные Condition для точечного пробуждения
❌ Наиболее сложная реализация из трёх

### 📊 Сравнение реализаций

| Характеристика | Synchronized | ReentrantLock | ReadWriteLock |
|----------------|:------------:|:-------------:|:-------------:|
| Сложность | 🟢 Простая | 🟡 Средняя | 🔴 Сложная |
| Раздельные условия | ❌ | ✅ | ✅ |
| Fair-режим | ❌ | ✅ | ✅ |
| Параллельное чтение | ❌ | ❌ | ✅ |
| Точечное пробуждение | ❌ | ✅ | ✅ |

---

## 📁 Структура проекта

```
src/
├── main/java/ru/solonchev/
│   ├── CustomBLockingQueue.java            # 📋 Интерфейс
│   ├── SynchronizedBlockingQueue.java      # 🔒 synchronized
│   ├── LockBLockingQueue.java              # 🔐 ReentrantLock
│   ├── ReadWriteLockBlockingQueue.java     # 📖 ReadWriteLock
│   ├── Main.java                           # ▶️ Демо Producer-Consumer
│   └── utility/
│       ├── LogUtility.java                 # 📝 Логирование
│       └── RandomUtility.java             # 🎲 Генерация случайных чисел
│
└── test/java/ru/solonchev/
    ├── SynchronizedBlockingQueueTest.java   # 🧪 Параметризованные тесты
    ├── TestUtility.java                     # 🛠️ Утилиты для тестов
    └── TestConstant.java                    # 📌 Константы тестов
```

---

## 🧪 Тестирование

Тесты написаны с использованием **JUnit 5** и **параметризованы** — каждый тест выполняется для **всех трёх реализаций**.

### Покрытие тестами

| Тест | Что проверяет |
|------|--------------|
| `enqueue...storesElement` | ✅ Базовое добавление и извлечение элемента |
| `enqueue...storesElementInOrder` | ✅ FIFO-порядок элементов |
| `enqueue...threadWaiting` | ✅ Блокировка при переполнении |
| `dequeue...threadWaiting` | ✅ Блокировка при пустой очереди |
| `enqueue...producerUnlocks` | ✅ Разблокировка производителя после извлечения элемента |
| `enqueueDequeue...allEnqueuedElementsAreDequeued` | ✅ Многопоточный стресс-тест с несколькими Producer/Consumer |

### Запуск тестов

```bash
mvn test
```

---

## ⚙️ Технологии

- ☕ **Java 25**
- 📦 **Maven**
- 🧪 **JUnit 5** (параметризованные тесты)
- 🌶️ **Lombok**
- 🏷️ **JetBrains Annotations** (`@NotNull`)

---
