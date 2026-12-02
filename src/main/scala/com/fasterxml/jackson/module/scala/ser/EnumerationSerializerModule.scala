package com.fasterxml.jackson.module.scala.ser

import com.fasterxml.jackson.core.JsonGenerator
import com.fasterxml.jackson.databind._
import com.fasterxml.jackson.databind.ser.{ContextualSerializer, Serializers}
import com.fasterxml.jackson.module.scala.util.Implicits._
import com.fasterxml.jackson.module.scala.{JacksonModule, JsonScalaEnumeration}

import java.lang.reflect.Field

trait ContextualEnumerationSerializer extends ContextualSerializer {
  self: JsonSerializer[_] =>

  override def createContextual(serializerProvider: SerializerProvider, beanProperty: BeanProperty): JsonSerializer[_] =
    Option(beanProperty)
      .optMap(_.getAnnotation(classOf[JsonScalaEnumeration]))
      .map(_ => new AnnotatedEnumerationSerializer)
      .getOrElse(this)
}

private object EnumerationSerializer {

  // The `$outer` field of a value class (the same few classes are shared by every Enumeration), so
  // that the fields of the class are not listed and searched for each value that is written.
  // ClassValue does not stop the classes from being unloaded.
  private val outerFields: ClassValue[Field] = new ClassValue[Field] {
    override def computeValue(valueClass: Class[_]): Field = {
      val field = valueClass.getSuperclass.getDeclaredFields.find(f => f.getName == "$outer")
        .getOrElse(throw new RuntimeException("failed to find $outer field on Enumeration class"))
      // setAccessible is needed for Scala 3.8+ (https://github.com/FasterXML/jackson-module-scala/issues/795)
      field.setAccessible(true)
      field
    }
  }

  // the name that is written for each Enumeration, keyed on the class of the Enumeration object
  private val enumClassNames: ClassValue[String] = new ClassValue[String] {
    override def computeValue(enumClass: Class[_]): String = enumClass.getName stripSuffix "$"
  }
}

/**
 * The implementation is taken from the code written by Greg Zoller, found here:
 * http://jira.codehaus.org/browse/JACKSON-211
 */
private class EnumerationSerializer extends JsonSerializer[scala.Enumeration#Value] with ContextualEnumerationSerializer {
  override def serialize(value: scala.Enumeration#Value, jgen: JsonGenerator, provider: SerializerProvider) = {
    val outerField = EnumerationSerializer.outerFields.get(value.asInstanceOf[AnyRef].getClass)
    val enumClass = EnumerationSerializer.enumClassNames.get(outerField.get(value).getClass)
    jgen.writeStartObject()
    jgen.writeStringField("enumClass", enumClass)
    jgen.writeStringField("value", value.toString)
    jgen.writeEndObject()
  }
}

private class AnnotatedEnumerationSerializer extends JsonSerializer[scala.Enumeration#Value] with ContextualEnumerationSerializer {
  override def serialize(value: scala.Enumeration#Value, jgen: JsonGenerator, provider: SerializerProvider): Unit = {
    provider.defaultSerializeValue(value.toString, jgen)
  }
}

private object EnumerationSerializerResolver extends Serializers.Base {

  private val EnumClass = classOf[scala.Enumeration#Value]

  override def findSerializer(config: SerializationConfig,
                              javaType: JavaType,
                              beanDescription: BeanDescription): JsonSerializer[_] = {
    val clazz = javaType.getRawClass

    if (EnumClass.isAssignableFrom(clazz)) {
      new EnumerationSerializer
    } else {
      None.orNull
    }
  }

}

trait EnumerationSerializerModule extends JacksonModule {
  override def getModuleName: String = "EnumerationSerializerModule"
  this += EnumerationSerializerResolver
}
