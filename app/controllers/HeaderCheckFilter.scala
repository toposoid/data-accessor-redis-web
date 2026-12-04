/*
 * Copyright (C) 2025  Linked Ideal LLC.[https://linked-ideal.com/]
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as
 * published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

import javax.inject.Inject
import org.apache.pekko.stream.Materializer
import play.api.mvc._
import scala.concurrent.{ExecutionContext, Future}
import com.ideal.linked.toposoid.common.TRANSVERSAL_STATE
import com.ideal.linked.toposoid.common.TransversalState
import play.api.libs.json.{Json, JsValue}
import io.lettuce.core.api.StatefulRedisConnection

class HeaderCheckFilter @Inject() (implicit val mat: Materializer, ec: ExecutionContext, val redisConnection: StatefulRedisConnection[String, String]) extends Filter {

  override def apply(nextFilter: RequestHeader => Future[Result])(requestHeader: RequestHeader): Future[Result] = {
    requestHeader.headers.get(TRANSVERSAL_STATE.str) match {
        case Some(x) => {
          val transversalState = Json.parse(x).as[TransversalState]
          val key:String = transversalState.userId + "." + "TOPOSOID_API_TOKEN"
          val asyncCommands = redisConnection.sync()
          Option(asyncCommands.get(key)) match {
            case Some(y) => {
              y.equals(transversalState.csrfToken) match {
                case true => nextFilter(requestHeader)
                case _ => Future.successful(Results.BadRequest("The API token is invalid."))
              }                  
            }
            case None => nextFilter(requestHeader)
          }              
        }
        case None => Future.successful(Results.BadRequest("TRANSVERSAL_STATE header is required"))
    }
  }
}