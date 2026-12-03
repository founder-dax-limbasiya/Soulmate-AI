#include "../app/src/main/cpp/warm_model_cache.h"
#include <cassert>
#include <future>
#include <thread>

int main() {
    WarmModelCache<int, int> cache;
    int loaded = 0;
    auto load = [&] { return std::make_shared<int>(++loaded); };
    auto first = cache.acquire(1, true, load);
    assert(cache.acquire(1, true, load) == first && loaded == 1);

    // Replacement and low-memory mode must never return old weights.
    auto replacement = cache.acquire(2, true, load);
    assert(*replacement == 2 && *first == 1);
    std::weak_ptr<int> uncached = cache.acquire(2, false, load);
    assert(uncached.expired() && loaded == 3);
    auto lease = cache.acquire(2, true, load);
    cache.evict();
    assert(*lease == 4 && *cache.acquire(2, true, load) == 5);

    std::promise<void> loading, resume;
    auto ready = loading.get_future();
    auto resumed = resume.get_future();
    std::thread worker([&] {
        auto inUse = cache.acquire(3, true, [&] {
            loading.set_value();
            resumed.wait();
            return std::make_shared<int>(42);
        });
        assert(*inUse == 42);
    });
    ready.wait();
    cache.evict();
    resume.set_value();
    worker.join();
    assert(*cache.acquire(3, true, load) == 6);
    auto failed = cache.acquire(4, true, [] { return std::shared_ptr<int>{}; });
    assert(!failed && *cache.acquire(4, true, load) == 7);
}
