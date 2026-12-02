package com.fasterxml.jackson.module.scala.modifiers

import com.fasterxml.jackson.databind.JavaType
import com.fasterxml.jackson.databind.`type`._
import com.fasterxml.jackson.module.scala.JacksonModule

import java.lang.reflect.Type
import scala.annotation.switch
import scala.collection._
import scala.collection.immutable.IntMap

private object ScalaTypeModifier {
  private val optionClass = classOf[Option[_]]
  private val eitherClass = classOf[Either[_, _]]
  private val mapClass = classOf[Map[_, _]]
  private val intClass = classOf[Int]
  private val intMapClass = classOf[IntMap[_]]
  private val longClass = classOf[Long]
  private val immutableLongMapClass = classOf[immutable.LongMap[_]]
  private val mutableLongMapClass = classOf[mutable.LongMap[_]]
  private val iterableOnceClass = classOf[IterableOnce[_]]

  private final val KindOther = 0
  private final val KindOption = 1
  private final val KindIntMap = 2
  private final val KindLongMap = 3
  private final val KindMap = 4
  private final val KindIterableOnce = 5
  private final val KindEither = 6

  // TypeFactory applies its modifiers every time that a type is constructed, including for types that it
  // has cached. That happens on every `readValue` call that is given a class or a JavaTypeable, so the
  // subtype checks are done once per class. ClassValue does not stop the classes from being unloaded.
  private val kinds: ClassValue[Integer] = new ClassValue[Integer] {
    override def computeValue(cls: Class[_]): Integer = {
      val kind =
        if (optionClass.isAssignableFrom(cls)) KindOption
        else if (mapClass.isAssignableFrom(cls)) {
          if (intMapClass.isAssignableFrom(cls)) KindIntMap
          else if (immutableLongMapClass.isAssignableFrom(cls) || mutableLongMapClass.isAssignableFrom(cls)) KindLongMap
          else KindMap
        }
        else if (iterableOnceClass.isAssignableFrom(cls)) KindIterableOnce
        else if (eitherClass.isAssignableFrom(cls)) KindEither
        else KindOther
      Integer.valueOf(kind)
    }
  }
}

class ScalaTypeModifier extends TypeModifier {
  import ScalaTypeModifier._

  override def modifyType(javaType: JavaType,
                          jdkType: Type,
                          context: TypeBindings,
                          typeFactory: TypeFactory): JavaType = {
    (kinds.get(javaType.getRawClass).intValue(): @switch) match {
      case KindOther => javaType
      case KindOption =>
        javaType match {
          case rt: ReferenceType => rt
          case _ => ReferenceType.upgradeFrom(javaType, javaType.containedTypeOrUnknown(0))
        }
      case KindIntMap =>
        MapLikeType.upgradeFrom(javaType, typeFactory.constructType(intClass), javaType.containedTypeOrUnknown(0))
      case KindLongMap =>
        MapLikeType.upgradeFrom(javaType, typeFactory.constructType(longClass), javaType.containedTypeOrUnknown(0))
      case KindMap =>
        MapLikeType.upgradeFrom(javaType, javaType.containedTypeOrUnknown(0), javaType.containedTypeOrUnknown(1))
      case KindIterableOnce =>
        CollectionLikeType.upgradeFrom(javaType, javaType.containedTypeOrUnknown(0))
      case KindEither =>
        // I'm not sure this is the right choice, but it's what the original module does
        ReferenceType.upgradeFrom(javaType, javaType)
    }
  }
}

trait ScalaTypeModifierModule extends JacksonModule {
  override def getModuleName: String = "ScalaTypeModifierModule"
  this += new ScalaTypeModifier
}