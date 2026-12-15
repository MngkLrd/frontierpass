import unittest
import gateway

class Tests(unittest.TestCase):
    def test_normalize(self):
        self.assertEqual(gateway.normalize({"source_slug":"google","text":"Great","rating":5},{})["source"],"Google Maps")
        self.assertEqual(gateway.normalize({"provider":"booking","source_slug":"2gis","text":"OK","rating":4},{})["source"],"Booking.com")
        self.assertIsNone(gateway.normalize({"text":""},{}))
        self.assertEqual(gateway.normalize({"text":"test","rating":"nan","review_url":"javascript:alert(1)"},{})["rating"],0)
    def test_pages(self):
        def mock(path,params,key):
            if path=="/sources": return {"data":[]}
            return {"data":[{"text":"Отзыв","source_slug":"yandex_maps","rating":5}],"has_next":params["offset"]==0}
        self.assertEqual(len(gateway.reviews(123,"test",mock)),2)
    def test_catalog(self):
        cat=[{"object_id":1,"name":"Кафе Тест","address":"Москва","category":"Кафе"}]
        calls=[]
        def fetch(obj,key):
            calls.append(obj)
            return [{"text":"Ок","source":"2ГИС","rating":5}]
        self.assertEqual(gateway.search(cat,"нет такого","test",fetch)["places"],[])
        self.assertEqual(gateway.search(cat,"тест москва","test",fetch)["places"][0]["id"],"rewio-1")
        self.assertEqual(calls,[1])
if __name__=="__main__": unittest.main()
