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

import com.google.inject.Inject
import controllers.HeaderValidator
import play.api.libs.json.Json
import play.api.mvc.*
import utils.Constants.responseNotAcceptable

import scala.concurrent.{ExecutionContext, Future}
import scala.util.matching.Regex
import scala.util.matching.Regex.Match

class ValidateAcceptHeaderAction @Inject() (implicit
    ec: ExecutionContext
) extends HeaderValidator {

  private val matchHeader: String => Option[Match] =
    new Regex("""^application/vnd[.]{1}hmrc[.]{1}(.*?)[+]{1}(.*)$""", "version", "contenttype").findFirstMatchIn(_)

  private val validateVersion: String => Boolean     = v => v == "1.0"
  private val validateContentType: String => Boolean = _ == "json"

  private val acceptHeaderValidationRules: Option[String] => Boolean =
    _.flatMap(a =>
      matchHeader(a).map(res => validateContentType(res.group("contenttype")) && validateVersion(res.group("version")))
    ).getOrElse(false)

  def apply(): ActionFilter[AuthenticatedRequest] =
    new ActionFilter[AuthenticatedRequest] {
      def filter[A](request: AuthenticatedRequest[A]): Future[Option[Result]] =
        Future.successful {
          if (acceptHeaderValidationRules(request.headers.get("Accept")))
            None
          else
            Some(NotAcceptable(Json.toJson(responseNotAcceptable)))
        }

      override protected def executionContext: ExecutionContext = ec
    }

}
