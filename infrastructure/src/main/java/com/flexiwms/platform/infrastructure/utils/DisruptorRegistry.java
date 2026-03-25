package com.flexiwms.platform.infrastructure.utils;


import com.flexiwms.platform.infrastructure.metrics.metricsBeans.IndividualDisruptorMetrics;
import com.lmax.disruptor.RingBuffer;
import com.lmax.disruptor.WaitStrategy;
import com.lmax.disruptor.dsl.ProducerType;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class DisruptorRegistry {

    private static DisruptorRegistry instance;

    static {
        instance = new DisruptorRegistry();
    }

    private final ConcurrentHashMap<String, DisruptorMetricCarrier> disruptorRegistryCache;

    private DisruptorRegistry() {
        this.disruptorRegistryCache = new ConcurrentHashMap<>(16, 0.75f, 2);
    }

    public static DisruptorRegistry getInstance() {
        return instance;
    }

    public void putDisruptorInRegistry(final String disruptorName,
                                       final RingBuffer<?> ringBuffer,
                                       final ProducerType producerType,
                                       final WaitStrategy waitStrategy,
                                       int numOfConsumers) {
        DisruptorMetricCarrier disruptorMetricCarrier = new DisruptorMetricCarrier();
        disruptorMetricCarrier.ringBuffer = ringBuffer;
        disruptorMetricCarrier.waitStrategy = waitStrategy;
        disruptorMetricCarrier.producerType = producerType;
        disruptorMetricCarrier.numOfConsumers = numOfConsumers;
        this.disruptorRegistryCache.putIfAbsent(disruptorName, disruptorMetricCarrier);
    }

    public final void gatherDisruptorMetrics(List<IndividualDisruptorMetrics> individualDisruptorMetricsList) {
        for (Map.Entry<String, DisruptorMetricCarrier> entry : this.disruptorRegistryCache.entrySet()) {
            final DisruptorMetricCarrier disruptorMetricCarrier = entry.getValue();

            IndividualDisruptorMetrics individualDisruptorMetrics = IndividualDisruptorMetrics.create();
            individualDisruptorMetrics.setDisruptorName(entry.getKey());
            individualDisruptorMetrics.setCurrentSize(
                    disruptorMetricCarrier.ringBuffer.getBufferSize()
                            - disruptorMetricCarrier.ringBuffer.remainingCapacity());
            individualDisruptorMetrics.setInitialSize(disruptorMetricCarrier.ringBuffer.getBufferSize());
            individualDisruptorMetrics.setNumOfConsumers(disruptorMetricCarrier.numOfConsumers);
            individualDisruptorMetrics.setWaitStrategy(
                    disruptorMetricCarrier.waitStrategy.getClass().getSimpleName());
            individualDisruptorMetricsList.add(individualDisruptorMetrics);
        }
    }

    private final class DisruptorMetricCarrier {
        RingBuffer<?> ringBuffer;
        ProducerType producerType;
        WaitStrategy waitStrategy;
        int numOfConsumers;
    }
}
