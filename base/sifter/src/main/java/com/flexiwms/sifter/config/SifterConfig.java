package com.flexiwms.sifter.config;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;
import com.flexiwms.platform.infrastructure.resources.ResourceFactory;
import com.flexiwms.platform.infrastructure.selector.mapselector.MapSelector;
import com.flexiwms.platform.infrastructure.utils.JsonHelper;
import com.flexiwms.sifter.util.ResourceUtil;
import org.apache.commons.lang3.StringUtils;

import java.net.URISyntaxException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@JsonIgnoreProperties(ignoreUnknown = true)
public class SifterConfig {

    @JsonProperty("sourceConfigs")
    private String sourceConfigs;

    @JsonProperty("sinkConfigs")
    private List<DestinationSink> sinkConfigs;

    // If this is true, the disjoint sifter with different consume pipelines will be used
    // this will imply that a new consume pipeline gets created for every sink with the same source. The consume pipeline will use properties
    // defined in the destination sink including the rewind offset, consumer group and the selectors.
    // The consumer group and rewind offset defined in the source will get overridden by the destination sink config
    @JsonProperty("isDisjoint")
    private boolean isDisjoint;

    public static SifterConfig parse(String sifterConfig) {
        return JsonHelper.getInstance().deserializeFromString(SifterConfig.class, sifterConfig);
    }

    // this is being used primarily by disjoint sifter where it applies selector only relevant to the particular sink
    public ResourceDefinition getSourceWithoutAppendedSelector() {
        return ResourceFactory.parse(sourceConfigs);
    }

    // The source with the selector string is used in the unified implementation, where all selectors related to each sink must be applied to the source,
    // and further filtering occurs when writing to the sink.
    public ResourceDefinition getSource() throws URISyntaxException {
        var source = getSourceConfigWithSelectorString();
        return ResourceFactory.parse(source);
    }

    // These methods have been modified only minimally to avoid introducing regression issues in the existing implementation.
    // Future enhancements or refactoring efforts can be done.
    public Map<MapSelector, ResourceDefinition> getSelectorsToResourceDefinitionMap() {
        Map<MapSelector, ResourceDefinition> selectorMap = new HashMap<>();
        this.getSinksConfigs().forEach((DestinationSink sink) ->
                selectorMap.put(MapSelector.createInstance(
                                URLDecoder.decode(sink.getCondition(), StandardCharsets.UTF_8)),
                        ResourceFactory.parse(sink.getSink()))
        );
        return selectorMap;
    }

    private String getSelectorString() {
        return this.getSinksConfigs()
                .stream()
                .map(DestinationSink::getCondition)
                .collect(Collectors.joining("-or-"));
    }

    // These methods have been modified only minimally to avoid introducing regression issues in the existing implementation.
    // Future enhancements or refactoring efforts can be done.
    private String getSourceConfigWithSelectorString() throws URISyntaxException {
        var selectorString = getSelectorString();
        if (StringUtils.isNotBlank(selectorString)) {
            selectorString = "(" + getSelectorString() + ")";

            var sourceConfigArr = ResourceUtil.splitCompositeResource(this.sourceConfigs);
            var sourceConfigArrLength = sourceConfigArr.length;
            StringBuilder finalSourceConfig = new StringBuilder();

            //append selector string to all the source configs
            for (int i = 0; i < sourceConfigArrLength - 1; i++) {
                var sourceConfigURI = ResourceUtil.appendSelectorToResourceURI(sourceConfigArr[i], selectorString);
                finalSourceConfig.append(sourceConfigURI);
                finalSourceConfig.append("^");
            }
            //append selector string to the last source configs without the joining caret at the end
            var updatedSourceConfig = ResourceUtil.appendSelectorToResourceURI(sourceConfigArr[sourceConfigArrLength - 1], selectorString);
            finalSourceConfig.append(updatedSourceConfig);
            return URLDecoder.decode(finalSourceConfig.toString(), StandardCharsets.UTF_8);
        }
        return this.getSourceConfigs();
    }

    public String getSourceConfigs() {
        return sourceConfigs;
    }

    public List<DestinationSink> getSinksConfigs() {
        return sinkConfigs;
    }

    public boolean isDisjoint() {
        return isDisjoint;
    }
}
