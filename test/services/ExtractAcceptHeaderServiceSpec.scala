/*
 * Copyright 2025 HM Revenue & Customs
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package services

import org.scalatestplus.play.guice.GuiceOneAppPerSuite
import play.api.test.Injecting
import services.ExtractAcceptHeaderService
import testUtils.BaseSpec

class ExtractAcceptHeaderServiceSpec extends BaseSpec with Injecting with GuiceOneAppPerSuite {

  val correlationId: String = generateUUId

  private val extractAcceptHeaderService: ExtractAcceptHeaderService = inject[ExtractAcceptHeaderService]

  "ValidateAcceptHeaderAction" must {
    "return 1.0" in {
      val result = extractAcceptHeaderService.extractAndValidateVersion(Some("application/vnd.hmrc.1.0+json"))
      result mustBe Some("1.0")
    }
    "return None when no version present" in {
      val result = extractAcceptHeaderService.extractAndValidateVersion(Some(""))
      result mustBe None
    }
    "return 2.0" in {
      val result = extractAcceptHeaderService.extractAndValidateVersion(Some("application/vnd.hmrc.2.0+json"))
      result mustBe Some("2.0")
    }
    "return None when invalid version present" in {
      val result = extractAcceptHeaderService.extractAndValidateVersion(Some("application/vnd.hmrc.3.0+json"))
      result mustBe None
    }    
    "return None when invalidly formatted version present" in {
      val result = extractAcceptHeaderService.extractAndValidateVersion(Some("application/vnd.hmrc.ab.5+json"))
      result mustBe None
    }
  }
}
