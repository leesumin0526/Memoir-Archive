from flask import Flask, request, jsonify
from PIL import Image
import easyocr
import torch
import random
import numpy as np
import re
from konlpy.tag import Okt
from transformers import AutoTokenizer, AutoModelForCausalLM

app = Flask(__name__)

# EasyOCR 초기화 (한국어, 영어 지원)
reader = easyocr.Reader(['ko', 'en'])

# KoNLPy 초기화
okt = Okt()

# KoGPT2 초기화 (텍스트 다듬기용)
kogpt_tokenizer = AutoTokenizer.from_pretrained("skt/kogpt2-base-v2")
kogpt_model = AutoModelForCausalLM.from_pretrained("skt/kogpt2-base-v2")

# 실용적인 단어들 (문서, 글, 편지 스타일)
practical_suffixes = [
    "문서", "글",  "메모", "노트", "카드"
]

# 의미있는 영어 단어 사전
meaningful_words = [
    'happy', 'love', 'dream', 'hope', 'peace', 'joy', 'smile', 'heart', 'soul', 'mind',
    'life', 'world', 'beauty', 'truth', 'wisdom', 'knowledge', 'freedom', 'courage',
    'strength', 'faith', 'trust', 'kindness', 'gentle', 'bright', 'warm', 'soft',
    'strong', 'brave', 'wise', 'good', 'great', 'wonderful', 'amazing', 'beautiful',
    'perfect', 'magic', 'mystery', 'adventure', 'journey', 'path', 'road', 'way',
    'light', 'dark', 'sun', 'moon', 'star', 'sky', 'earth', 'nature', 'flower',
    'tree', 'river', 'mountain', 'ocean', 'sea', 'wind', 'rain', 'snow', 'spring',
    'summer', 'autumn', 'winter', 'morning', 'night', 'day', 'time', 'moment',
    'memory', 'future', 'past', 'present', 'now', 'always', 'forever', 'never',
    'friend', 'family', 'home', 'house', 'room', 'door', 'window', 'wall', 'floor',
    'book', 'story', 'tale', 'poem', 'song', 'music', 'dance', 'art', 'color',
    'red', 'blue', 'green', 'yellow', 'white', 'black', 'gold', 'silver', 'purple'
]

def clean_ocr_text(text):
    """OCR 결과에서 괄호와 특수문자 제거"""
    import re
    
    # 괄호와 특수문자 제거
    cleaned = re.sub(r'[\(\)\[\]\{\}\'\"]', '', text)
    
    # 연속된 공백을 하나로
    cleaned = re.sub(r'\s+', ' ', cleaned)
    
    # 앞뒤 공백 제거
    cleaned = cleaned.strip()
    
    return cleaned

def improve_text_with_rules(text):
    """규칙 기반으로 일반적인 OCR 오류 수정"""
    try:
        if not text or len(text) < 5:
            return text
        
        improved = text
        
        # 일반적인 OCR 오류 패턴 수정
        corrections = {
            # 조사 오류
            '올': '을',
            '올': '을',
            '올': '을',
            '올': '을',
            '올': '을',
            
            # 어미 오류
            '들어올니다': '들어옵니다',
            '들어올게요': '들어올게요',
            '들어올거예요': '들어올 거예요',
            '들어올수': '들어올 수',
            '들어올때': '들어올 때',
            
            
            # 띄어쓰기 오류
            '들어올니다': '들어옵니다',
            '들어올수': '들어올 수',
            '들어올때': '들어올 때',
            '들어올거예요': '들어올 거예요',
            
            # 기타 일반적인 오류
            'r바르고': '바르고',
            'r고운': '고운',
            'r우리말': '우리말',
            'r글귀': '글귀'
        }
        
        # 수정 적용
        for wrong, correct in corrections.items():
            improved = improved.replace(wrong, correct)
        
        # 띄어쓰기 개선 (간단한 규칙)
        improved = re.sub(r'([가-힣])([을를이])', r'\1 \2', improved)  # 조사 앞 띄어쓰기
        improved = re.sub(r'([가-힣])([이에])', r'\1 \2', improved)    # 조사 앞 띄어쓰기
        
        # 연속된 공백 정리
        improved = re.sub(r'\s+', ' ', improved)
        improved = improved.strip()
        
        return improved
        
    except Exception as e:
        print(f"규칙 기반 텍스트 수정 오류: {e}")
        return text

def improve_text_with_kogpt2(text):
    """KoGPT2를 사용해서 텍스트를 문맥에 맞게 다듬기"""
    try:
        if not text or len(text) < 5:
            return text
        
        # 더 구체적인 프롬프트 생성
        prompt = f"""다음 텍스트를 자연스럽고 올바른 한국어 문장으로 다듬어주세요. 
해시태그나 특수문자는 사용하지 말고, 단순히 문장만 수정해주세요.

원본: {text}
수정된 문장:"""
        
        # 토큰화
        inputs = kogpt_tokenizer.encode(prompt, return_tensors="pt")
        
        # 텍스트 생성 (더 짧게)
        with torch.no_grad():
            outputs = kogpt_model.generate(
                inputs,
                max_length=50,  # 더 짧게
                num_return_sequences=1,
                temperature=0.3,  # 더 낮게 (덜 창의적)
                do_sample=True,
                pad_token_id=kogpt_tokenizer.eos_token_id,
                early_stopping=True
            )
        
        # 결과 디코딩
        generated_text = kogpt_tokenizer.decode(outputs[0], skip_special_tokens=True)
        
        # 프롬프트 부분 제거하고 결과만 추출
        improved_text = generated_text.replace(prompt, "").strip()
        
        # 첫 번째 줄만 사용하고 해시태그 제거
        improved_text = improved_text.split('\n')[0]
        improved_text = re.sub(r'#\w+', '', improved_text)  # 해시태그 제거
        improved_text = re.sub(r'\s+', ' ', improved_text)  # 연속 공백 제거
        improved_text = improved_text.strip()
        
        # 결과가 너무 짧거나 의미없으면 원본 반환
        if len(improved_text) < 3 or improved_text == "":
            return text
        
        return improved_text
        
    except Exception as e:
        print(f"KoGPT2 텍스트 개선 오류: {e}")
        return text

def extract_meaningful_words(text):
    """텍스트에서 의미있는 영어 단어 추출"""
    try:
        # 영어 단어만 추출 (3글자 이상)
        english_words = re.findall(r'\b[a-zA-Z]{3,}\b', text.lower())
        
        # 의미있는 단어만 필터링
        meaningful_found = [word for word in english_words if word in meaningful_words]
        
        return meaningful_found
    except:
        return []

def extract_korean_adjectives(text):
    """한국어 텍스트에서 형용사와 부사 추출"""
    try:
        # 형태소 분석
        pos_tags = okt.pos(text)
        
        # 형용사와 부사 추출 (2글자 이상)
        adjectives = []
        for word, pos in pos_tags:
            if pos in ['Adjective', 'Verb'] and len(word) >= 2:
                # 동사인 경우 '~하는' 형태로 변환
                if pos == 'Verb':
                    if word.endswith('다'):
                        word = word[:-1] + '는'
                    else:
                        word = word + '는'
                adjectives.append(word)
        
        return adjectives
    except:
        return []

def generate_emotional_name(text):
    """텍스트를 바탕으로 감성적인 이름 생성"""
    try:
        if not text or text.strip() == "":
            return "빈 페이지"
        
        # 의미있는 영어 단어 추출
        meaningful_words_found = extract_meaningful_words(text)
        
        # 한국어 형용사/부사 추출
        korean_adjectives = extract_korean_adjectives(text)
        
        # 제목인지 확인 (짧고 명사적인 텍스트)
        text_length = len(text.strip())
        if text_length < 20 and not any(word in text for word in ['을', '를', '이', '가', '에', '에서', '로', '으로']):
            # 제목으로 판단 - "일기"로 끝나는 이름 생성
            if korean_adjectives:
                prefix = random.choice(korean_adjectives)
                base_name = f"{prefix} 일기"
            else:
                # 기본 감성어들
                default_adjectives = ['특별한', '소중한', '아름다운', '따뜻한', '신나는', '감동적인']
                prefix = random.choice(default_adjectives)
                base_name = f"{prefix} 일기"
        else:
            # 일반 텍스트 - 기존 방식
            suffix = random.choice(practical_suffixes)
            
            # 한국어 형용사가 있으면 사용, 없으면 기본 감성어 사용
            if korean_adjectives:
                prefix = random.choice(korean_adjectives)
                base_name = f"{prefix} {suffix}"
            else:
                # 기본 감성어들
                default_adjectives = ['사랑하는', '힘내는', '감동적인', '아름다운', '따뜻한', '신나는']
                prefix = random.choice(default_adjectives)
                base_name = f"{prefix} {suffix}"
        
        # 의미있는 영어 단어가 있으면 추가 (괄호 없이)
        if meaningful_words_found:
            selected_word = random.choice(meaningful_words_found)
            final_name = f"{base_name} {selected_word}"
        else:
            final_name = base_name
                
        return final_name
                
    except Exception as e:
        print(f"이름 생성 오류: {e}")
        return "특별한 순간"

@app.route('/analyze', methods=['POST'])
def analyze():
    if 'image' not in request.files:
        return jsonify({"text": "", "keywords": []})
    
    image_file = request.files['image']
    image = Image.open(image_file.stream)
    
    # 이미지 정보 출력 (디버깅용)
    print(f"이미지 크기: {image.size}")
    print(f"이미지 모드: {image.mode}")
    
    if image.mode != 'RGB':
        image = image.convert('RGB')
    
    try:
        # PIL Image를 numpy 배열로 변환
        image_array = np.array(image)
        
        # EasyOCR로 텍스트 추출
        results = reader.readtext(image_array)
        
        # 모든 추출된 텍스트를 합치기 (신뢰도 검증 없이)
        extracted_texts = []
        for (bbox, text, confidence) in results:
            extracted_texts.append(text)
        
        extracted_text = " ".join(extracted_texts)
        
        # 텍스트 정리 (괄호, 특수문자 제거)
        cleaned_text = clean_ocr_text(extracted_text)
        
        # 규칙 기반으로 텍스트 개선
        improved_text = improve_text_with_rules(cleaned_text)
        
        print(f"원본 OCR 결과: '{extracted_text}'")  # 디버깅용
        print(f"정리된 텍스트: '{cleaned_text}'")  # 디버깅용
        print(f"개선된 텍스트: '{improved_text}'")  # 디버깅용
        print(f"전체 결과: {results}")  # 디버깅용
        
        # 빈 결과 처리
        if not improved_text or improved_text.strip() == "":
            improved_text = "텍스트를 인식할 수 없습니다"
        
        # 감성적 이름 생성
        emotional_name = generate_emotional_name(improved_text)
        
        print(f"생성된 이름: {emotional_name}")  # 디버깅용
        
        return jsonify({"text": improved_text, "keywords": [emotional_name]})
    
    except Exception as e:
        print(f"전체 분석 오류: {e}")  # 디버깅용
        return jsonify({"text": f"OCR 오류: {str(e)}", "keywords": ["오류"]})

@app.route('/analyze-multiple', methods=['POST'])
def analyze_multiple():
    images = request.files.getlist('images')
    if not images:
        return jsonify({"message": "여러 장 업로드 분석은 준비 중입니다."})
    return jsonify({"message": "여러 장 업로드 분석은 준비 중입니다."})

if __name__ == '__main__':
    app.run(host='0.0.0.0', port=5001, debug=True)