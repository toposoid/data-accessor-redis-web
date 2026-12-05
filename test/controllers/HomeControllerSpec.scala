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

package controllers

import com.ideal.linked.toposoid.common.{TRANSVERSAL_STATE, TransversalState}
import com.ideal.linked.toposoid.protocol.model.redis.KeyValueStoreInfo
import com.typesafe.scalalogging.LazyLogging
import org.scalatest.{BeforeAndAfter, BeforeAndAfterAll}
import org.scalatestplus.play.PlaySpec
import org.scalatestplus.play.guice.GuiceOneAppPerSuite
import play.api.Play.materializer
import play.api.http.Status.OK
import play.api.libs.json.Json
import play.api.test.Helpers._
import play.api.test._
import javax.inject._

import scala.io.Source
import io.lettuce.core.api.StatefulRedisConnection
import com.google.inject.{TypeLiteral, Key, Injector}
import play.api.inject.BindingKey
import com.ideal.linked.toposoid.common.security.RsaUtils

class HomeControllerSpec extends PlaySpec with GuiceOneAppPerSuite with BeforeAndAfterAll with Injecting{

  lazy val redisConnection: StatefulRedisConnection[String, String] = {
    val guiceInjector = app.injector.instanceOf[Injector]
    val key = Key.get(new TypeLiteral[StatefulRedisConnection[String, String]] {})
    guiceInjector.getInstance(key)
  }

  val apiToken = "hauApeYNdWgUg4Td0mT38d/TKx1hWX2QdbRc2kXPRi7iYIW9X+SmhnmivFuiPsLNOzaeIDPCpopZaMQE8JCkAA=="  
  val initialToken = RsaUtils.encrypt("ossuser"+apiToken) 
  val transversalStateOnBadToken:String = Json.toJson(TransversalState(userId = "ossuser", roleId = -1, username="guest", csrfToken="xxxx")).toString()
  val transversalStateOnInitialState:String = Json.toJson(TransversalState(userId = "ossuser", roleId = -1, username="guest", csrfToken=initialToken)).toString()
  val transversalState:String = Json.toJson(TransversalState(userId = "ossuser", roleId = -1, username="guest", csrfToken=apiToken)).toString()

  override def beforeAll(): Unit = {          
      val key: String =  "ossuser.TOPOSOID_API_TOKEN" 
      val asyncCommands = redisConnection.sync()
      asyncCommands.del(key)
  }

  "Set API_TOKEN key" should {
    "returns an appropriate response" in {
      //val controller: HomeController = inject[HomeController]
      val fr = FakeRequest(POST, "/getData")
        .withHeaders("Content-type" -> "application/json", TRANSVERSAL_STATE.str -> transversalStateOnInitialState)
        .withJsonBody(Json.parse(f"""{"identifier":"ossuser", "key":"TOPOSOID_API_TOKEN", "value":""}"""))
      val result = route(app, fr).get  
      status(result) mustBe OK
      contentType(result) mustBe Some("application/json")
      assert(contentAsString(result) == f"""{"identifier":"ossuser","key":"TOPOSOID_API_TOKEN","value":"$apiToken"}""")
      
      val fr2 = FakeRequest(POST, "/getData")
        .withHeaders("Content-type" -> "application/json", TRANSVERSAL_STATE.str -> transversalStateOnBadToken)
        .withJsonBody(Json.parse("""{"identifier":"ossuser", "key":"TOPOSOID_API_TOKEN", "value":""}"""))
      val result2 = route(app, fr2).get  
      //val result2 = call(controller.getData(), fr2)
      status(result2) mustBe 400

      val fr3 = FakeRequest(POST, "/getData")
        .withHeaders("Content-type" -> "application/json", TRANSVERSAL_STATE.str -> transversalState)
        .withJsonBody(Json.parse("""{"identifier":"ossuser", "key":"TOPOSOID_API_TOKEN", "value":""}"""))
      val result3 = route(app, fr3).get  
      status(result3) mustBe OK
      contentType(result3) mustBe Some("application/json")
      assert(contentAsString(result3) == f"""{"identifier":"ossuser","key":"TOPOSOID_API_TOKEN","value":"$apiToken"}""")

    }
  }

  "Access with unregistered key" should {
    "returns an appropriate response" in {
      //val controller: HomeController = inject[HomeController]
      val fr2 = FakeRequest(POST, "/getData")
        .withHeaders("Content-type" -> "application/json", TRANSVERSAL_STATE.str -> transversalState)
        .withJsonBody(Json.parse("""{"identifier":"ossuser", "key":"xyz", "value":""}"""))
      val result2 = route(app, fr2).get  
      //val result2 = call(controller.getData(), fr2)
      status(result2) mustBe OK
      contentType(result2) mustBe Some("application/json")
      assert(contentAsString(result2) == """{"identifier":"ossuser","key":"xyz","value":""}""")

    }
  }


  "Two accesses of setData and getData and removeData" should {
    "returns an appropriate response" in {
      //val controller: HomeController = inject[HomeController]
      val fr = FakeRequest(POST, "/setData")
        .withHeaders("Content-type" -> "application/json", TRANSVERSAL_STATE.str -> transversalState)
        .withJsonBody(Json.parse("""{"identifier":"ossuser", "key":"hoge", "value":"fuga"}"""))
      //val result= call(controller.setData(), fr)
      val result = route(app, fr).get  
      status(result) mustBe OK
      contentType(result) mustBe Some("application/json")
      assert(contentAsString(result) == """{"status":"Ok","message":""}""")

      val fr2 = FakeRequest(POST, "/getData")
        .withHeaders("Content-type" -> "application/json", TRANSVERSAL_STATE.str -> transversalState)
        .withJsonBody(Json.parse("""{"identifier":"ossuser", "key":"hoge", "value":""}"""))
      //val result2 = call(controller.getData(), fr2)
      val result2 = route(app, fr2).get
      status(result2) mustBe OK
      contentType(result2) mustBe Some("application/json")
      assert(contentAsString(result2) == """{"identifier":"ossuser","key":"hoge","value":"fuga"}""")

      val fr3 = FakeRequest(POST, "/removeData")
        .withHeaders("Content-type" -> "application/json", TRANSVERSAL_STATE.str -> transversalState)
        .withJsonBody(Json.parse("""{"identifier":"ossuser", "key":"hoge", "value":""}"""))
      //val result3 = call(controller.removeData(), fr3)
      val result3 = route(app, fr3).get
      status(result3) mustBe OK
      contentType(result3) mustBe Some("application/json")
      assert(contentAsString(result3) == """{"status":"Ok","message":""}""")

    }
  }


  /*
  "Two accesses of setData and getData and removeData2 " should {
    "returns an appropriate response" in {
      val value = Source.fromResource("resources/json2-2.txt").mkString
      val controller: HomeController = inject[HomeController]

      val fr = FakeRequest(POST, "/setData")
        .withHeaders("Content-type" -> "application/json", TRANSVERSAL_STATE.str -> transversalState)
        .withJsonBody(Json.toJson(KeyValueStoreInfo(identifier = "test-user", key="hoge", value=value)))
      val result = call(controller.setData(), fr)
      status(result) mustBe OK
      contentType(result) mustBe Some("application/json")
      assert(contentAsString(result) == """{"status":"Ok","message":""}""")
    }
  }
   */

}
