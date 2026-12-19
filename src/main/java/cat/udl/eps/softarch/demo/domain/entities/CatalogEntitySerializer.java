package cat.udl.eps.softarch.demo.domain.entities;

import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.BeanDescription;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueSerializer;
import tools.jackson.databind.introspect.AnnotatedMember;
import tools.jackson.databind.introspect.BeanPropertyDefinition;
import tools.jackson.databind.util.NameTransformer;

/**
 * Serializes a catalog entry in the two ways the API needs (#114):
 * <ul>
 *   <li>As a reference inside another resource ({@code Meetup.category}, {@code Participation.status}…): just its id,
 *   e.g. {@code "SPORTS"}, the counterpart of {@link CatalogEntityDeserializer}.</li>
 *   <li>As a resource of its own catalog endpoint ({@code /categories}, {@code /meetupStatuses}…): Spring HATEOAS
 *   unwraps the entity into the {@code EntityModel}, so {@link #unwrappingSerializer} writes its properties
 *   ({@code id}, {@code description}, {@code color}…).</li>
 * </ul>
 * A {@code @JsonValue} cannot do the second part: Spring HATEOAS rejects it in an {@code EntityModel}.
 */
public class CatalogEntitySerializer extends ValueSerializer<CatalogEntity> {

    @Override
    public void serialize(CatalogEntity value, JsonGenerator gen, SerializationContext ctxt) throws JacksonException {
        gen.writeString(value.getId());
    }

    @Override
    public ValueSerializer<CatalogEntity> unwrappingSerializer(NameTransformer unwrapper) {
        return new Unwrapping();
    }

    /**
     * Writes the catalog entry's properties without the enclosing object, for the {@code EntityModel} of the
     * catalog endpoints.
     */
    static class Unwrapping extends ValueSerializer<CatalogEntity> {

        /**
         * Deliberately {@code false}. Spring Data REST's {@code NestedEntitySerializer} asks this to decide how to
         * write an entity nested in another resource: {@code false} makes it keep the plain value, so
         * {@code Meetup.category} stays {@code "SPORTS"} instead of becoming an object. The {@code EntityModel} of
         * the catalog endpoints uses this serializer without asking.
         */
        @Override
        public boolean isUnwrappingSerializer() {
            return false;
        }

        @Override
        public void serialize(CatalogEntity value, JsonGenerator gen, SerializationContext ctxt) throws JacksonException {
            BeanDescription description = ctxt.introspectBeanDescription(ctxt.constructType(value.getClass()));
            for (BeanPropertyDefinition property : description.findProperties()) {
                AnnotatedMember accessor = property.getAccessor();
                if (accessor == null || !property.couldSerialize()) {
                    continue;
                }
                gen.writeName(property.getName());
                ctxt.writeValue(gen, accessor.getValue(value));
            }
        }
    }
}
