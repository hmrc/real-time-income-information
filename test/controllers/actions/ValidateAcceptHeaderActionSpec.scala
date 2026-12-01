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

package controllers.actions

import org.scalatest.matchers.must.Matchers.*
import org.scalatestplus.play.guice.GuiceOneAppPerSuite
import play.api.mvc.{AnyContentAsEmpty, Result, Results}
import play.api.test.Helpers.*
import play.api.test.{FakeRequest, Injecting}
import uk.gov.hmrc.auth.core.Enrolments
import utils.BaseSpec

import scala.concurrent.Future

class ValidateAcceptHeaderActionSpec extends BaseSpec with Injecting with GuiceOneAppPerSuite {

  val correlationId: String = generateUUId

  object Harness extends Results {
    val validateAcceptHeaderAction: ValidateAcceptHeaderAction = inject[ValidateAcceptHeaderAction]

    def test(acceptHeader: String): Future[Result] = {
      val authRequest =
        AuthenticatedRequest(FakeRequest().withHeaders("Accept" -> acceptHeader), AuthDetails(Enrolments(Set.empty)))
      validateAcceptHeaderAction()
        .invokeBlock(authRequest, (_: AuthenticatedRequest[AnyContentAsEmpty.type]) => Future.successful(Ok))
    }
  }

  "ValidateAcceptHeaderAction" must {
    "return OK when 1.0 present" in {
      val result = Harness.test("application/vnd.hmrc.1.0+json")
      status(result) mustBe OK
    }
    "return OK when no version present" in {
      val result = Harness.test("")
      status(result) mustBe OK
    }
    "return OK when 2.0 present" in {
      val result = Harness.test("application/vnd.hmrc.2.0+json")
      status(result) mustBe OK
    }
    "return NOT ACCEPTABLE when invalid version present" in {
      val result = Harness.test("application/vnd.hmrc.33.5+json")
      status(result) mustBe NOT_ACCEPTABLE
    }
  }
}
