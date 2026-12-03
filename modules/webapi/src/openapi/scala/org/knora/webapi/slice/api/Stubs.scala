/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.api

import zio.*

import java.lang.reflect.InvocationHandler
import java.lang.reflect.InvocationTargetException
import java.lang.reflect.Method
import java.lang.reflect.Modifier
import java.lang.reflect.Proxy
import scala.reflect.ClassTag
import scala.util.Try

/**
 * Non-null stand-ins for services the endpoint classes only capture in closures. ZIO cannot hold `null` in an
 * environment (`ZEnvironment` stores services in a `ConcurrentHashMap`), so a stub is a real instance: a [[Proxy]] for
 * a trait, the constructor applied to `null`s for a class. Calling a stub fails, which is intended.
 */
object Stubs {

  def stub[A](using ct: ClassTag[A]): A = stubOf(ct.runtimeClass, depth = 0).asInstanceOf[A]

  // A constructor argument is itself a stub (down to MaxDepth), because constructors dereference their arguments.
  private val MaxDepth = 3

  private def stubOf(cls: Class[?], depth: Int): AnyRef =
    if (cls.isInterface) proxy(cls)
    else if (Modifier.isAbstract(cls.getModifiers))
      throw IllegalArgumentException(s"cannot stub abstract ${cls.getName}")
    else {
      val ctor = cls.getDeclaredConstructors.maxBy(c => (c.getParameterCount, c.toString))
      ctor.setAccessible(true)
      val args = ctor.getParameterTypes.map(t => argument(t, depth + 1))
      try ctor.newInstance(args*).asInstanceOf[AnyRef]
      catch {
        case e: InvocationTargetException =>
          throw IllegalStateException(
            s"${cls.getName} rejects stub constructor arguments: build it real or stub it by hand in OpenApiSpecGenerator",
            e.getCause,
          )
      }
    }

  private def argument(t: Class[?], depth: Int): AnyRef =
    if (t.isPrimitive) defaultFor(t)
    else if (t == classOf[String]) ""
    else if (depth > MaxDepth || Modifier.isFinal(t.getModifiers) && t.getName.startsWith("java.")) null
    else Try(stubOf(t, depth)).getOrElse(null)

  def stubLayer[A: Tag: ClassTag]: ULayer[A] = ZLayer.succeed(stub[A])

  private def defaultFor(t: Class[?]): AnyRef =
    if (t == java.lang.Boolean.TYPE) java.lang.Boolean.FALSE
    else if (t == java.lang.Long.TYPE) java.lang.Long.valueOf(0L)
    else if (t == java.lang.Integer.TYPE) java.lang.Integer.valueOf(0)
    else if (t == java.lang.Double.TYPE) java.lang.Double.valueOf(0d)
    else if (t == java.lang.Float.TYPE) java.lang.Float.valueOf(0f)
    else if (t == java.lang.Short.TYPE) java.lang.Short.valueOf(0.toShort)
    else if (t == java.lang.Byte.TYPE) java.lang.Byte.valueOf(0.toByte)
    else java.lang.Character.valueOf(0.toChar)

  private def proxy(cls: Class[?]): AnyRef =
    Proxy.newProxyInstance(
      cls.getClassLoader,
      Array(cls),
      new InvocationHandler {
        override def invoke(self: AnyRef, method: Method, args: Array[AnyRef]): AnyRef =
          method.getName match {
            case "toString" if method.getParameterCount == 0 => s"stub ${cls.getName}"
            case "hashCode" if method.getParameterCount == 0 => Integer.valueOf(java.lang.System.identityHashCode(self))
            case "equals" if method.getParameterCount == 1   => java.lang.Boolean.valueOf(self eq args(0))
            case name                                        =>
              throw UnsupportedOperationException(
                s"stub ${cls.getName}.$name called while generating the OpenAPI spec: " +
                  "build it real in OpenApiSpecGenerator, as AuthenticatorLive is",
              )
          }
      },
    )
}
