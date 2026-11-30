/*
 * Copyright 2026 HM Revenue & Customs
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

package controllers

import controllers.actions.AuthenticatedRequest
import play.api.libs.json.Json
import play.api.mvc.*
import utils.Constants.responseNotAcceptable

import scala.concurrent.{ExecutionContext, Future}
import scala.util.matching.Regex
import scala.util.matching.Regex.Match

trait HeaderValidator extends Results {

  private def validateVersion[T](allowed: Seq[T], version: T): Boolean =
    allowed.contains(version)

  private def validateContentType(contentType: String): Boolean =
    contentType == "json"

  private def matchHeader(value: String): Option[Match] =
    new Regex("^application/vnd[.]{1}hmrc[.]{1}(.*?)[+]{1}(.*)$", "version", "contenttype").findFirstMatchIn(value)

  def acceptHeaderValidationRules(allowed: String*)(headerValue: Option[String]): Option[String] =
    for {
      value <- headerValue
      res   <- matchHeader(value)
      contentType = res.group("contenttype")
      version     = res.group("version")
      if validateContentType(contentType) && validateVersion(allowed, version)
    } yield version

  def validateAccept(rules: Option[String] => Boolean)(implicit
      ec: ExecutionContext
  ): ActionFilter[AuthenticatedRequest] =
    new ActionFilter[AuthenticatedRequest] {

      def filter[A](request: AuthenticatedRequest[A]): Future[Option[Result]] =
        Future.successful {
          if (rules(request.headers.get("Accept"))) {
            None
          } else {
            Some(NotAcceptable(Json.toJson(responseNotAcceptable)))
          }
        }

      override protected def executionContext: ExecutionContext = ec
    }

}
