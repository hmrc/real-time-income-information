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

///*
// * Copyright 2025 HM Revenue & Customs
// *
// * Licensed under the Apache License, Version 2.0 (the "License");
// * you may not use this file except in compliance with the License.
// * You may obtain a copy of the License at
// *
// *     http://www.apache.org/licenses/LICENSE-2.0
// *
// * Unless required by applicable law or agreed to in writing, software
// * distributed under the License is distributed on an "AS IS" BASIS,
// * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
// * See the License for the specific language governing permissions and
// * limitations under the License.
// */
//
//package controllers.actions
//
//import com.google.inject.{ImplementedBy, Inject}
//import play.api.libs.json.Json.toJson
//import play.api.mvc.Results.BadRequest
//import play.api.mvc._
//import utils.Constants
//
//import scala.concurrent.{ExecutionContext, Future}
//
//class ValidateAcceptHeaderImpl @Inject()()(implicit ec: ExecutionContext) extends ValidateAcceptHeader {
//
//  override def apply(correlationId: String): ValidateAcceptHeaderAction =
//    new ValidateAcceptHeaderAction {
//
//      override protected def filter[A](request: AuthenticatedRequest[A]): Future[Option[Result]] = {
//        val correlationIdRegex = """^[a-fA-F0-9]{8}-[a-fA-F0-9]{4}-[a-fA-F0-9]{4}-[a-fA-F0-9]{4}-[a-fA-F0-9]{12}$""".r
//
//        val optResult: Option[Result] = correlationId match {
//          case correlationIdRegex(_*) => None
//          case _                      => Some(BadRequest(toJson(Constants.responseInvalidCorrelationId)))
//        }
//
//        Future.successful(optResult)
//      }
//
//      override protected def executionContext: ExecutionContext = ec
//    }
//
//}
//
//trait ValidateAcceptHeaderAction extends ActionFilter[AuthenticatedRequest]
//
//@ImplementedBy(classOf[ValidateAcceptHeaderImpl])
//trait ValidateAcceptHeader {
//  def apply(correlationId: String): ValidateAcceptHeaderAction
//}
