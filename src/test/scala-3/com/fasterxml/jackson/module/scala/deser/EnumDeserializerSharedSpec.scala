package com.fasterxml.jackson.module.scala.deser

import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec

enum SharedProbeEnum {
  case Red, Green, Blue
}

enum OtherSharedProbeEnum {
  case Green, Yellow
}

class EnumDeserializerSharedSpec extends AnyWordSpec with Matchers {

  "tryValueOf" should {
    "find the case that goes by the name, on each call" in {
      for (_ <- 1 to 3) {
        EnumDeserializerShared.tryValueOf(classOf[SharedProbeEnum], "Green") shouldEqual Some(SharedProbeEnum.Green)
        EnumDeserializerShared.tryValueOf(classOf[SharedProbeEnum], "Blue") shouldEqual Some(SharedProbeEnum.Blue)
      }
    }
    "keep the cases of different enums apart" in {
      for (_ <- 1 to 3) {
        EnumDeserializerShared.tryValueOf(classOf[SharedProbeEnum], "Green") shouldEqual Some(SharedProbeEnum.Green)
        EnumDeserializerShared.tryValueOf(classOf[OtherSharedProbeEnum], "Green") shouldEqual Some(OtherSharedProbeEnum.Green)
      }
    }
    "throw for a name no case goes by, on each call" in {
      for (_ <- 1 to 2) {
        an[java.lang.reflect.InvocationTargetException] should be thrownBy
          EnumDeserializerShared.tryValueOf(classOf[SharedProbeEnum], "Purple")
      }
    }
    "find nothing for a class with no valueOf(String)" in {
      for (_ <- 1 to 2) {
        EnumDeserializerShared.tryValueOf(classOf[String], "Green") shouldBe empty
      }
    }
  }

  "matchBasedOnOrdinal" should {
    "find the case that goes by the name, on each call" in {
      for (_ <- 1 to 3) {
        EnumDeserializerShared.matchBasedOnOrdinal(classOf[SharedProbeEnum], "Blue") shouldEqual Some(SharedProbeEnum.Blue)
        EnumDeserializerShared.matchBasedOnOrdinal(classOf[OtherSharedProbeEnum], "Yellow") shouldEqual Some(OtherSharedProbeEnum.Yellow)
      }
    }
    "find nothing for a name no case goes by" in {
      for (_ <- 1 to 2) {
        EnumDeserializerShared.matchBasedOnOrdinal(classOf[SharedProbeEnum], "Yellow") shouldBe empty
      }
    }
    "find nothing for a class with no fromOrdinal" in {
      EnumDeserializerShared.matchBasedOnOrdinal(classOf[String], "Green") shouldBe empty
    }
  }
}
