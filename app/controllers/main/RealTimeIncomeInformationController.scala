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

package controllers.main

import com.google.inject.{Inject, Singleton}
import controllers.HeaderValidator
import controllers.actions.{AuthAction, AuthenticatedRequest, ValidateCorrelationId}
import models.*
import play.api.Logger
import play.api.libs.json.*
import play.api.mvc.*
import services.{AuditService, RealTimeIncomeInformationService, RequestDetailsService}
import uk.gov.hmrc.play.bootstrap.backend.controller.BackendController
import utils.Constants.*

import scala.concurrent.{ExecutionContext, Future}
import scala.util.control.NonFatal
import scala.util.matching.Regex
import scala.util.matching.Regex.Match
import scala.util.{Failure, Success, Try}

@Singleton
class RealTimeIncomeInformationController @Inject() (
    rtiiService: RealTimeIncomeInformationService,
    auditService: AuditService,
    auth: AuthAction,
    validateCorrelationId: ValidateCorrelationId,
    requestDetailsService: RequestDetailsService,
    cc: ControllerComponents
)(implicit
    ec: ExecutionContext
) extends BackendController(cc)
    with HeaderValidator {

  private val logger: Logger = Logger(this.getClass)

  def preSchemaValidation(correlationId: String): Action[JsValue] =
    authenticateAndValidate(correlationId).async(parse.json) { implicit request =>
      (parseJson andThen serviceName andThen filterFields andThen validateDate andThen getResult)(request) {
        requestDetails =>
          auditService.rtiiAudit(correlationId, requestDetails)
          rtiiService.retrieveCitizenIncome(requestDetails) map {
            case filteredResponse: DesFilteredSuccessResponse        => Ok(Json.toJson(filteredResponse))
            case noMatchResponse: DesSuccessResponse                 => Ok(Json.toJson(noMatchResponse))
            case singleFailureResponse: DesSingleFailureResponse     => failureResponseToResult(singleFailureResponse)
            case multipleFailureResponse: DesMultipleFailureResponse => BadRequest(Json.toJson(multipleFailureResponse))
            case noResponse: DesNoResponse                           => ServiceUnavailable(Json.toJson(noResponse))
            case unexpectedResponse: DesUnexpectedResponse           => InternalServerError(Json.toJson(unexpectedResponse))
          } recover {
            case NonFatal(_) =>
              ServiceUnavailable(Json.toJson(responseServiceUnavailable))
          }
      }
    }

  private def serviceName(
      input: Either[DesSingleFailureResponse, RequestDetails]
  ): Either[DesSingleFailureResponse, RequestDetails] =
    input.flatMap(requestDetailsService.processServiceName)

  private def filterFields(input: Either[DesSingleFailureResponse, RequestDetails])(implicit
      ar: AuthenticatedRequest[?]
  ): Either[DesSingleFailureResponse, RequestDetails] =
    input.flatMap(requestDetailsService.processFilterFields(_))

  private val parseJson: Request[JsValue] => Either[DesSingleFailureResponse, RequestDetails] = { request =>
    Try(request.body.validate[RequestDetails]) match {
      case Success(JsSuccess(value, _)) => Right(value)
      case Success(JsError(fieldErrors)) =>
        val error = fieldErrors.map(_._1)
        Left(invalidPayloadWithMsg("Invalid Payload. Invalid " + error.mkString(", ").replace("/", "")))
      case Failure(exception) => Left(invalidPayloadWithMsg(exception.getMessage))
    }
  }

  private val validateDate
      : Either[DesSingleFailureResponse, RequestDetails] => Either[DesSingleFailureResponse, RequestDetails] =
    _.flatMap(requestDetailsService.validateDates)

  private val getResult
      : Either[DesSingleFailureResponse, RequestDetails] => (RequestDetails => Future[Result]) => Future[Result] =
    either => func => either.fold(singleFailure => Future.successful(BadRequest(Json.toJson(singleFailure))), func)

  val matchHeader: String => Option[Match] =
    new Regex("""^application/vnd[.]{1}hmrc[.]{1}(.*?)[+]{1}(.*)$""", "version", "contenttype").findFirstMatchIn(_)

  val validateVersion: String => Boolean     = _ == "1.0"
  val validateContentType: String => Boolean = _ == "json"

  val acceptHeaderValidationRules: Option[String] => Boolean =
    _.flatMap(a =>
      matchHeader(a).map(res => validateContentType(res.group("contenttype")) && validateVersion(res.group("version")))
    ).getOrElse(false)

  protected val validateAcceptHeader: ActionFilter[AuthenticatedRequest] = validateAccept(acceptHeaderValidationRules)

  private def authenticateAndValidate(id: String): ActionBuilder[AuthenticatedRequest, AnyContent] =
    auth andThen validateCorrelationId(id) andThen validateAcceptHeader

  private def failureResponseToResult(response: DesSingleFailureResponse): Result =
    Map(
      errorCodeServerError        -> InternalServerError(Json.toJson(response)),
      errorCodeNotFoundNino       -> NotFound(Json.toJson(response)),
      errorCodeNotFound           -> NotFound(Json.toJson(response)),
      errorCodeServiceUnavailable -> ServiceUnavailable(Json.toJson(response)),
      errorCodeInvalidCorrelation -> BadRequest(Json.toJson(response)),
      errorCodeInvalidDateRange   -> BadRequest(Json.toJson(response)),
      errorCodeInvalidDatesEqual  -> BadRequest(Json.toJson(response)),
      errorCodeInvalidPayload     -> BadRequest(Json.toJson(response))
    ).withDefault { _ =>
      //$COVERAGE-OFF$
      logger.error(s"Error from DES does not match schema: $response")
      logger.error(
        s"DES response schema mismatch status=$response.status"
      )
      //$COVERAGE-ON$
      InternalServerError(Json.toJson(response))
    }(response.code)

}
