package com.fasterxml.jackson.module.scala.modifiers

import com.fasterxml.jackson.databind.JavaType
import com.fasterxml.jackson.databind.`type`.{CollectionLikeType, MapLikeType, ReferenceType}
import com.fasterxml.jackson.databind.json.JsonMapper
import com.fasterxml.jackson.module.scala.{BaseSpec, DefaultScalaModule}

import scala.collection.{immutable, mutable}

object ScalaTypeModifierTest {
  case class Plain(name: String)
}

class ScalaTypeModifierTest extends BaseSpec {
  import ScalaTypeModifierTest._

  private val typeFactory = JsonMapper.builder().addModule(DefaultScalaModule).build().getTypeFactory

  // each type is constructed twice, as the second call is answered from the cache of the modifier
  private def construct(cls: Class[_]): JavaType = {
    val first = typeFactory.constructType(cls)
    val second = typeFactory.constructType(cls)
    second shouldEqual first
    second.getClass shouldEqual first.getClass
    second
  }

  "ScalaTypeModifier" should "leave a class that is not a Scala container as it is" in {
    val javaType = construct(classOf[Plain])
    javaType.isReferenceType shouldBe false
    javaType.isCollectionLikeType shouldBe false
    javaType.isMapLikeType shouldBe false
    construct(classOf[String]).getRawClass shouldEqual classOf[String]
  }

  it should "make a reference type of Option and its subclasses" in {
    construct(classOf[Option[_]]) shouldBe a[ReferenceType]
    construct(classOf[Some[_]]) shouldBe a[ReferenceType]
    construct(None.getClass) shouldBe a[ReferenceType]
  }

  it should "make a reference type of Either and its subclasses" in {
    construct(classOf[Either[_, _]]) shouldBe a[ReferenceType]
    construct(classOf[Right[_, _]]) shouldBe a[ReferenceType]
  }

  it should "make a collection like type of Seq and Set classes" in {
    construct(classOf[Seq[_]]) shouldBe a[CollectionLikeType]
    construct(classOf[List[_]]) shouldBe a[CollectionLikeType]
    construct(classOf[immutable.Set[_]]) shouldBe a[CollectionLikeType]
    construct(classOf[mutable.ArrayBuffer[_]]) shouldBe a[CollectionLikeType]
    construct(classOf[Iterator[_]]) shouldBe a[CollectionLikeType]
  }

  it should "make a map like type of Map classes" in {
    construct(classOf[Map[_, _]]) shouldBe a[MapLikeType]
    construct(classOf[immutable.TreeMap[_, _]]) shouldBe a[MapLikeType]
    construct(classOf[mutable.HashMap[_, _]]) shouldBe a[MapLikeType]
  }

  it should "give IntMap an int key and LongMap a long key" in {
    val intMapType = construct(classOf[immutable.IntMap[_]])
    intMapType shouldBe a[MapLikeType]
    intMapType.getKeyType.getRawClass shouldEqual classOf[Int]

    val immutableLongMapType = construct(classOf[immutable.LongMap[_]])
    immutableLongMapType shouldBe a[MapLikeType]
    immutableLongMapType.getKeyType.getRawClass shouldEqual classOf[Long]

    val mutableLongMapType = construct(classOf[mutable.LongMap[_]])
    mutableLongMapType shouldBe a[MapLikeType]
    mutableLongMapType.getKeyType.getRawClass shouldEqual classOf[Long]
  }

  it should "keep the type parameters of a parametric type" in {
    val seqType = typeFactory.constructParametricType(classOf[Seq[_]], classOf[Plain])
    seqType shouldBe a[CollectionLikeType]
    seqType.getContentType.getRawClass shouldEqual classOf[Plain]

    val mapType = typeFactory.constructParametricType(classOf[Map[_, _]], classOf[String], classOf[Plain])
    mapType shouldBe a[MapLikeType]
    mapType.getKeyType.getRawClass shouldEqual classOf[String]
    mapType.getContentType.getRawClass shouldEqual classOf[Plain]

    val optionType = typeFactory.constructParametricType(classOf[Option[_]], classOf[Plain])
    optionType shouldBe a[ReferenceType]
    optionType.getReferencedType.getRawClass shouldEqual classOf[Plain]
  }
}
