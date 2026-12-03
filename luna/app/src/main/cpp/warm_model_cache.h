#pragma once

#include <memory>
#include <mutex>
#include <optional>
#include <utility>

// The caller owns a lease for the entire inference. A lifecycle event can
// evict the cached lease without interrupting or waiting for native inference.
template <class Key, class Model>
class WarmModelCache {
    using Lease = std::shared_ptr<Model>;
    std::mutex mutex_;
    unsigned long long epoch_ = 0;
    std::optional<Key> key_;
    Lease cached_;

public:
    template <class Load>
    Lease acquire(const Key& key, bool retain, Load load) {
        Lease retired;
        unsigned long long epoch;
        {
            std::lock_guard<std::mutex> lock(mutex_);
            if (retain && cached_ && key_ && *key_ == key) return cached_;
            retired = std::move(cached_);
            key_.reset();
            epoch = epoch_;
        }
        retired.reset();
        auto model = load();
        if (retain && model) {
            std::lock_guard<std::mutex> lock(mutex_);
            // Don't reinsert after a background/low-memory eviction.
            if (epoch_ == epoch) {
                key_ = key;
                cached_ = model;
            }
        }
        return model;
    }

    void evict() {
        Lease retired;
        {
            std::lock_guard<std::mutex> lock(mutex_);
            ++epoch_;
            key_.reset();
            retired = std::move(cached_);
        }
    }
};
